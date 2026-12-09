package com.homeverse.core

import java.security.MessageDigest

enum class TxKind { ATM_WITHDRAWAL, ONLINE_PAYMENT }

/** What the notification listener hands us. Never persisted. */
data class RawNotification(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTimeMillis: Long,
)

data class ParsedTransaction(
    val kind: TxKind,
    val amountMinor: Long,
    val sourceApp: String,
    val merchant: String?,
    val reference: String?,
    val dateMillis: Long,
    val fingerprint: String,
    val ruleName: String,
)

sealed class ParseResult {
    data class Detected(val tx: ParsedTransaction) : ParseResult()
    data class Ignored(val reason: String) : ParseResult()
}

/**
 * A configurable detection rule. [trigger] decides whether a notification looks like this kind of
 * transaction; the optional regexes override the built-in amount / merchant / reference extraction
 * (first capture group is used). [packages] empty = any monitored app.
 *
 * Safety filters (OTP, login, failed, incoming money...) ALWAYS run first and cannot be overridden
 * by a rule, so a loose custom rule can never turn an OTP into an expense.
 */
data class ParserRule(
    val name: String,
    val kind: TxKind,
    val trigger: Regex,
    val amount: Regex? = null,
    val merchant: Regex? = null,
    val reference: Regex? = null,
    val packages: Set<String> = emptySet(),
)

object DefaultRules {
    private val I = setOf(RegexOption.IGNORE_CASE)

    val atm = ParserRule(
        name = "ATM / cash withdrawal",
        kind = TxKind.ATM_WITHDRAWAL,
        trigger = Regex("\\b(atm|cash[- ]?withdrawal|cash[- ]?withdrawn|withdrawn|withdrawal|withdrew|cash[- ]?out)\\b", I),
    )
    val online = ParserRule(
        name = "Online / digital payment",
        kind = TxKind.ONLINE_PAYMENT,
        trigger = Regex("\\b(paid|payment|purchase[d]?|debited|spent|sent|transferred|transfer|bill|pos|e-?commerce|online|successful(ly)?|mobile load|load|recharge|bheje|bheja|bhejay|bhej diye|ada|kharch)\\b", I),
    )

    /** ATM first: an "ATM debit" must not be read as an online payment. */
    val all: List<ParserRule> = listOf(atm, online)
}

class NotificationParser(private val rules: List<ParserRule> = DefaultRules.all) {

    fun parse(n: RawNotification): ParseResult {
        val text = normalize("${n.title}. ${n.text}")
        if (text.length < 8) return ParseResult.Ignored("empty notification")

        blockReason(text)?.let { return ParseResult.Ignored(it) }

        val rule = rules.firstOrNull { r ->
            (r.packages.isEmpty() || n.packageName in r.packages) && r.trigger.containsMatchIn(text)
        } ?: return ParseResult.Ignored("not a withdrawal or payment message")

        val amount = extractAmount(text, rule.amount)
            ?: return ParseResult.Ignored("no amount found")
        if (amount <= 0L) return ParseResult.Ignored("zero amount")

        val ref = extractReference(text, rule.reference)
        val merchant = if (rule.kind == TxKind.ONLINE_PAYMENT) extractMerchant(text, rule.merchant) else null

        val fp = fingerprint(n.packageName, rule.kind, amount, ref ?: text)
        return ParseResult.Detected(
            ParsedTransaction(
                kind = rule.kind,
                amountMinor = amount,
                sourceApp = n.appLabel.ifBlank { n.packageName },
                merchant = merchant,
                reference = ref,
                dateMillis = n.postTimeMillis,
                fingerprint = fp,
                ruleName = rule.name,
            )
        )
    }

    companion object {
        private val I = setOf(RegexOption.IGNORE_CASE)

        private val OTP = Regex("\\b(otp|one[- ]?time|verification code|passcode|security code|do not share|don'?t share|never share|pin|cvv|password)\\b", I)
        private val LOGIN = Regex("\\b(log(ged)?[- ]?in|sign(ed)?[- ]?in|new device|device (added|registered)|login)\\b", I)
        private val FAILED = Regex("\\b(fail(ed|ure)?|declined|unsuccessful|insufficient|reversed|reversal|refund(ed)?|cancell?ed|rejected|unable|not (?:successful|completed)|error)\\b", I)
        private val INCOMING = Regex("\\b(credited|received|receive|deposit(ed)?|cash[- ]?in|added to your|top[- ]?up)\\b", I)
        private val STRONG_OUT = Regex("\\b(debited|withdrawn|withdrawal|withdrew|paid|purchase[d]?|spent|sent|transferred|recharge|mobile load|bheje|bheja|bhejay)\\b", I)
        private val BALANCE_CTX = Regex("(balance|\\bbal\\b|available|avail\\b|\\bfee\\b|charge|limit|\\btax\\b|\\bwht\\b)", I)

        private val AMOUNT = Regex(
            "(?:pkr|rs\\.?|rupees)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)|([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:pkr|rs\\b|rupees)",
            I,
        )
        private val MERCHANT = Regex(
            "\\b(?:at|to|merchant[:\\s]+|from)\\s+([A-Za-z0-9][A-Za-z0-9 &.'\\-]{1,38}?)(?=\\s+(?:on|via|using|with|ref|trx|txn|tid|trans|transaction|has|is|dated|for|from|at|successful|successfully)\\b|[.,;\\n]|\\s*$)",
            I,
        )
        private val REFERENCE = Regex(
            "\\b(?:tid|txn|trx|trans(?:action)?|ref(?:erence)?)\\s*(?:id|no|number|#)?\\s*[:#.\\-]?\\s*((?=[A-Z0-9]*\\d)[A-Z0-9]{6,20})\\b",
            I,
        )

        fun normalize(s: String): String = s.replace(Regex("\\s+"), " ").trim()

        /** Returns the reason a message must never be treated as a transaction, or null. */
        fun blockReason(text: String): String? {
            if (OTP.containsMatchIn(text)) return "OTP / security code message"
            if (LOGIN.containsMatchIn(text)) return "login or device alert"
            if (FAILED.containsMatchIn(text)) return "failed / declined / reversed transaction"
            if (INCOMING.containsMatchIn(text) && !STRONG_OUT.containsMatchIn(text)) return "incoming money, not an expense"
            return null
        }

        fun extractAmount(text: String, override: Regex? = null): Long? {
            if (override != null) {
                val m = override.find(text) ?: return null
                return Money.parseMinor(m.groupValues.getOrNull(1).orEmpty())
            }
            var prevEnd = 0
            for (m in AMOUNT.findAll(text)) {
                val ctxStart = maxOf(prevEnd, m.range.first - 30)
                val ctx = text.substring(ctxStart, m.range.first)
                prevEnd = m.range.last + 1
                if (BALANCE_CTX.containsMatchIn(ctx)) continue
                val raw = m.groups[1]?.value ?: m.groups[2]?.value ?: continue
                Money.parseMinor(raw)?.let { return it }
            }
            return null
        }

        fun extractMerchant(text: String, override: Regex? = null): String? {
            val raw = (override ?: MERCHANT).find(text)?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', '-', ' ')
                ?: return null
            val lower = raw.lowercase()
            if (raw.length < 2) return null
            if (lower.startsWith("your ") || lower.startsWith("a/c") || lower.startsWith("account") ||
                lower.startsWith("ac ") || lower == "you" || raw.all { it.isDigit() }
            ) return null
            return raw
        }

        fun extractReference(text: String, override: Regex? = null): String? =
            (override ?: REFERENCE).find(text)?.groupValues?.getOrNull(1)?.uppercase()

        fun fingerprint(pkg: String, kind: TxKind, amountMinor: Long, basis: String): String {
            val raw = "$pkg|$kind|$amountMinor|${basis.lowercase().replace(Regex("\\s+"), " ").trim()}"
            return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }
    }
}

/** An already-stored detection, used to reject duplicates. */
data class KnownTx(
    val fingerprint: String?,
    val reference: String?,
    val dateMillis: Long,
)

object Dedupe {
    /** Apps re-post the same notification within seconds; identical text a few minutes later is a new payment. */
    const val WINDOW_MILLIS = 2 * 60 * 1000L

    fun isDuplicate(c: ParsedTransaction, known: List<KnownTx>): Boolean = known.any {
        (c.reference != null && it.reference.equals(c.reference, ignoreCase = true)) ||
            (it.fingerprint == c.fingerprint && Math.abs(it.dateMillis - c.dateMillis) <= WINDOW_MILLIS)
    }
}
