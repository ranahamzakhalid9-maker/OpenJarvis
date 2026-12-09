package com.homeverse.core

import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val UTC = ZoneId.of("UTC")
private fun ms(y: Int, m: Int, d: Int, h: Int = 12) = ZonedDateTime.of(y, m, d, h, 0, 0, 0, UTC).toInstant().toEpochMilli()

private fun n(text: String, title: String = "", pkg: String = "pk.test.app", label: String = "TestApp", t: Long = 1_000_000L) =
    RawNotification(pkg, label, title, text, t)

private fun NotificationParser.detected(raw: RawNotification): ParsedTransaction =
    (parse(raw) as? ParseResult.Detected)?.tx ?: error("expected detection but got ${parse(raw)}")

private fun NotificationParser.ignored(raw: RawNotification) {
    val r = parse(raw)
    assertTrue(r is ParseResult.Ignored, "expected ignore but got $r")
}

class MoneyTest {
    @Test fun parsesAndFormats() {
        assertEquals(1_000_000L, Money.parseMinor("10,000"))
        assertEquals(250_050L, Money.parseMinor("2,500.50"))
        assertEquals(150_000L, Money.parseMinor("Rs. 1,500/-"))
        assertNull(Money.parseMinor("abc"))
        assertNull(Money.parseMinor("-5"))
        assertEquals("PKR 10,000", Money.format(1_000_000L))
        assertEquals("PKR 2,500.50", Money.format(250_050L))
        assertEquals("2500.5", Money.toInputText(250_050L))
    }
}

class ParserTest {
    private val p = NotificationParser()

    // ---- ATM ----
    @Test fun atmWithdrawal() {
        val tx = p.detected(n("Rs. 10,000 has been withdrawn from your account at ATM Gulberg Lahore on 09-Dec-26. Ref No 482910553. Available balance Rs. 45,200.", "HBL Alert"))
        assertEquals(TxKind.ATM_WITHDRAWAL, tx.kind)
        assertEquals(1_000_000L, tx.amountMinor)
        assertEquals("482910553", tx.reference)
    }
    @Test fun atmDebitCardPkrSuffix() {
        val tx = p.detected(n("ATM cash withdrawal of PKR 5,000.00 successful. TID: 77hd8231", "Debit Card"))
        assertEquals(TxKind.ATM_WITHDRAWAL, tx.kind)
        assertEquals(500_000L, tx.amountMinor)
    }
    @Test fun atmNotMistakenForOnline() {
        // "debited" is an online trigger, but ATM rule must win.
        val tx = p.detected(n("Your account has been debited Rs 20,000 by ATM withdrawal."))
        assertEquals(TxKind.ATM_WITHDRAWAL, tx.kind)
    }

    // ---- Online ----
    @Test fun jazzcashPayment() {
        val tx = p.detected(n("You have paid Rs 2,500 to Daraz Online successful. TID 9283746501. Balance Rs 1,200", "JazzCash", "com.techlogix.mobilinkcustomer", "JazzCash"))
        assertEquals(TxKind.ONLINE_PAYMENT, tx.kind)
        assertEquals(250_000L, tx.amountMinor)
        assertEquals("JazzCash", tx.sourceApp)
        assertEquals("Daraz Online", tx.merchant)
        assertEquals("9283746501", tx.reference)
    }
    @Test fun cardPurchaseMerchant() {
        val tx = p.detected(n("Debit card purchase of PKR 1,250.75 at Imtiaz Super Market on 09/12. Trx ID 55AB90123"))
        assertEquals(TxKind.ONLINE_PAYMENT, tx.kind)
        assertEquals(125_075L, tx.amountMinor)
        assertEquals("Imtiaz Super Market", tx.merchant)
    }
    @Test fun balanceAmountIsNotPickedAsPayment() {
        val tx = p.detected(n("Available balance Rs. 99,000. Rs 500 paid to Foodpanda. Txn 1234567"))
        assertEquals(50_000L, tx.amountMinor)
    }
    @Test fun feeAmountIsSkipped() {
        val tx = p.detected(n("Rs 3,000 sent to Ali. Fee Rs 15. TID 8899001122"))
        assertEquals(300_000L, tx.amountMinor)
    }
    @Test fun noMerchantIsFine() {
        val tx = p.detected(n("Rs 700 debited from your account."))
        assertNull(tx.merchant)
    }

    // ---- Must be ignored ----
    @Test fun otpIgnored() {
        p.ignored(n("Your OTP for payment of Rs 2,500 is 482913. Do not share it with anyone."))
        p.ignored(n("OTP for ATM withdrawal Rs 10,000 is 7711"))
    }
    @Test fun loginAlertIgnored() {
        p.ignored(n("New login to your account from a new device at 09:12"))
        p.ignored(n("You have logged in to Easypaisa app successfully"))
    }
    @Test fun balanceAlertIgnored() {
        p.ignored(n("Your available balance is Rs. 45,200 as of 09-Dec."))
    }
    @Test fun failedIgnored() {
        p.ignored(n("Transaction failed. Payment of Rs 2,500 to Daraz was declined."))
        p.ignored(n("ATM withdrawal of Rs 10,000 unsuccessful due to insufficient funds"))
        p.ignored(n("Refund of Rs 1,000 for your purchase has been processed"))
    }
    @Test fun incomingMoneyIgnored() {
        p.ignored(n("Rs 5,000 has been credited to your account"))
        p.ignored(n("You have received Rs 2,000 from Ahmed"))
    }
    @Test fun unrelatedIgnored() {
        p.ignored(n("Hey, are we meeting tomorrow?", "Ali"))
        p.ignored(n("Your package is out for delivery", "Daraz"))
        p.ignored(n("50% off sale! Shop now and pay less", "Promo"))
    }
    @Test fun customRuleCannotOverrideOtpSafety() {
        val loose = NotificationParser(listOf(ParserRule("loose", TxKind.ONLINE_PAYMENT, Regex(".*"))))
        loose.ignored(n("Your OTP for Rs 500 is 1234"))
    }
    @Test fun customRuleWorks() {
        val rules = listOf(
            ParserRule("Bank X", TxKind.ONLINE_PAYMENT, Regex("spent on card", RegexOption.IGNORE_CASE), amount = Regex("amt=([0-9,.]+)")),
        ) + DefaultRules.all
        val tx = NotificationParser(rules).detected(n("Spent on card amt=1,234.50 shop"))
        assertEquals(123_450L, tx.amountMinor)
        assertEquals("Bank X", tx.ruleName)
    }
    @Test fun packageScopedRule() {
        val rules = listOf(ParserRule("OnlyA", TxKind.ONLINE_PAYMENT, Regex("paid"), packages = setOf("a.b.c")))
        NotificationParser(rules).ignored(n("You paid Rs 100 to X", pkg = "other.pkg"))
    }

    @Test fun easypaisaVariants() {
        assertEquals(50_000L, p.detected(n("Rs. 500 has been sent to 03001234567. Transaction ID: 12345678901", "Easypaisa")).amountMinor)
        assertEquals(40_000L, p.detected(n("Rs 400 mobile load successful for 03001234567. TID 1122334455", "Easypaisa")).amountMinor)
        assertEquals(50_000L, p.detected(n("Aap ne Rs. 500 03001234567 ko bheje. TID 12345678901", "Easypaisa")).amountMinor)
        p.ignored(n("Payment Successful", "Easypaisa"))            // no amount: cannot invent one
        p.ignored(n("Your Easypaisa account balance is Rs 5,000", "Easypaisa"))
        p.ignored(n("Login successful. Your OTP is 1234", "Easypaisa"))
    }

    // ---- Dedupe ----
    @Test fun duplicateByReference() {
        val a = p.detected(n("Rs 500 paid to Foodpanda. TID 1234567890", t = 0))
        val b = p.detected(n("Payment successful: PKR 500 Foodpanda (TID 1234567890)", pkg = "other", t = 9_999_999))
        assertTrue(Dedupe.isDuplicate(b, listOf(KnownTx(a.fingerprint, a.reference, a.dateMillis))))
    }
    @Test fun repostedNotificationIsDuplicateButLaterIdenticalIsNot() {
        val a = p.detected(n("Rs 500 paid to Foodpanda.", t = 1_000_000))
        val repost = p.detected(n("Rs 500 paid to Foodpanda.", t = 1_030_000))
        val later = p.detected(n("Rs 500 paid to Foodpanda.", t = 1_000_000 + 10 * 60_000))
        val known = listOf(KnownTx(a.fingerprint, null, a.dateMillis))
        assertTrue(Dedupe.isDuplicate(repost, known))
        assertFalse(Dedupe.isDuplicate(later, known))
    }
    @Test fun differentAmountsDifferentFingerprint() {
        val a = p.detected(n("Rs 500 paid to Foodpanda."))
        val b = p.detected(n("Rs 600 paid to Foodpanda."))
        assertNotEquals(a.fingerprint, b.fingerprint)
    }
}

class AllocationTest {
    @Test fun mustEqualWithdrawal() {
        // 10,000 = 4,000 + 2,000 + 3,000 + 1,000
        val ok = AllocationValidator.check(1_000_000, mapOf(1L to 400_000, 2L to 200_000, 3L to 300_000, 4L to 100_000), 0)
        assertTrue(ok.ok); assertEquals(0, ok.remainingMinor)
        val under = AllocationValidator.check(1_000_000, mapOf(1L to 400_000), 0)
        assertFalse(under.ok); assertEquals(600_000, under.remainingMinor)
        val over = AllocationValidator.check(1_000_000, mapOf(1L to 900_000, 2L to 200_000), 0)
        assertFalse(over.ok); assertEquals(-100_000, over.remainingMinor)
    }
    @Test fun explicitUnallocatedCounts() {
        val r = AllocationValidator.check(1_000_000, mapOf(1L to 400_000), 600_000)
        assertTrue(r.ok); assertEquals(600_000, r.unallocatedMinor)
    }
}

class CashLedgerTest {
    @Test fun noDoubleCounting() {
        // Withdraw 10,000; earmark 4,000 groceries / 2,000 transport / 4,000 unallocated. Spend 1,500 groceries.
        val s = CashLedger.summarize(
            withdrawalAmounts = listOf(1_000_000),
            allocations = listOf(AllocationRow(1, 400_000), AllocationRow(2, 200_000)),
            cashSpends = listOf(CashSpendRow(1, 150_000)),
        )
        assertEquals(1_000_000, s.withdrawnMinor)
        assertEquals(150_000, s.spentMinor)
        assertEquals(850_000, s.remainingMinor)
        assertEquals(400_000, s.unallocatedMinor)
        assertEquals(250_000, s.perCategory[1]!!.leftMinor)
        assertEquals(200_000, s.perCategory[2]!!.leftMinor)
    }
    @Test fun overspendingACategoryEatsUnallocated() {
        val s = CashLedger.summarize(listOf(1_000_000), listOf(AllocationRow(1, 400_000)), listOf(CashSpendRow(1, 500_000)))
        assertEquals(-100_000, s.perCategory[1]!!.leftMinor)
        assertEquals(500_000, s.unallocatedMinor) // 6,000 unallocated − 1,000 overflow
        assertEquals(500_000, s.remainingMinor)
    }
    @Test fun multipleWithdrawalsAccumulate() {
        val s = CashLedger.summarize(listOf(500_000, 300_000), listOf(AllocationRow(1, 500_000)), emptyList())
        assertEquals(800_000, s.remainingMinor)
        assertEquals(300_000, s.unallocatedMinor)
    }
}

class ReportTest {
    @Test fun monthlyTotalsComeOnlyFromExpensesNotWithdrawals() {
        val exp = listOf(
            ExpenseRow(300_000, 1, ExpenseKind.ONLINE, ms(2026, 12, 3)),
            ExpenseRow(450_000, 1, ExpenseKind.CASH, ms(2026, 12, 3, 18)),
            ExpenseRow(200_000, 2, ExpenseKind.CASH, ms(2026, 12, 20)),
            ExpenseRow(999_999, 3, ExpenseKind.ONLINE, ms(2026, 11, 30)), // other month
        )
        val w = listOf(WithdrawalRow(1_000_000, ms(2026, 12, 1)), WithdrawalRow(555, ms(2026, 11, 1)))
        val r = ReportEngine.monthReport(YearMonth.of(2026, 12), exp, w, UTC)
        assertEquals(950_000, r.totalExpensesMinor)
        assertEquals(300_000, r.onlineMinor)
        assertEquals(650_000, r.cashSpentMinor)
        assertEquals(1_000_000, r.atmWithdrawnMinor)
        assertEquals(listOf(1L, 2L), r.categories.map { it.categoryId })
        assertEquals(750_000, r.categories[0].totalMinor)
        assertEquals(2, r.categories[0].count)
        assertEquals(31, r.daily.size)
        assertEquals(750_000, r.daily[2].totalMinor) // Dec 3
        assertEquals(r.totalExpensesMinor, r.daily.sumOf { it.totalMinor })
        assertEquals(r.totalExpensesMinor, r.categories.sumOf { it.totalMinor })
    }
}
