package com.homeverse.ai.data

import android.content.Context
import com.homeverse.core.DefaultRules
import com.homeverse.core.ParserRule
import com.homeverse.core.TxKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** A user-defined detection rule, stored as JSON so formats can be tuned without a new app release. */
data class CustomRule(
    val name: String,
    val kind: TxKind,
    val triggerRegex: String,
    val amountRegex: String = "",
    val merchantRegex: String = "",
    val referenceRegex: String = "",
) {
    fun toParserRule(): ParserRule? = try {
        val i = setOf(RegexOption.IGNORE_CASE)
        ParserRule(
            name = name, kind = kind, trigger = Regex(triggerRegex, i),
            amount = amountRegex.takeIf { it.isNotBlank() }?.let { Regex(it, i) },
            merchant = merchantRegex.takeIf { it.isNotBlank() }?.let { Regex(it, i) },
            reference = referenceRegex.takeIf { it.isNotBlank() }?.let { Regex(it, i) },
        )
    } catch (_: Exception) { null }   // a bad regex must never crash the listener
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("homeverse_prefs", Context.MODE_PRIVATE)

    private val _paused = MutableStateFlow(sp.getBoolean(K_PAUSED, false))
    val paused: StateFlow<Boolean> = _paused
    fun setPaused(v: Boolean) { sp.edit().putBoolean(K_PAUSED, v).apply(); _paused.value = v }

    private val _monitored = MutableStateFlow(sp.getStringSet(K_APPS, DEFAULT_APPS) ?: DEFAULT_APPS)
    val monitored: StateFlow<Set<String>> = _monitored
    fun setMonitored(apps: Set<String>) { sp.edit().putStringSet(K_APPS, apps.toSet()).apply(); _monitored.value = apps.toSet() }

    private val _rules = MutableStateFlow(loadRules())
    val customRules: StateFlow<List<CustomRule>> = _rules
    fun setCustomRules(rules: List<CustomRule>) {
        val arr = JSONArray()
        rules.forEach {
            arr.put(JSONObject().put("name", it.name).put("kind", it.kind.name).put("trigger", it.triggerRegex)
                .put("amount", it.amountRegex).put("merchant", it.merchantRegex).put("reference", it.referenceRegex))
        }
        sp.edit().putString(K_RULES, arr.toString()).apply()
        _rules.value = rules
    }

    /** Custom rules first, then the built-in ATM and online rules. */
    fun parserRules(): List<ParserRule> = _rules.value.mapNotNull { it.toParserRule() } + DefaultRules.all

    private fun loadRules(): List<CustomRule> = try {
        val arr = JSONArray(sp.getString(K_RULES, "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            CustomRule(o.getString("name"), TxKind.valueOf(o.getString("kind")), o.getString("trigger"),
                o.optString("amount"), o.optString("merchant"), o.optString("reference"))
        }
    } catch (_: Exception) { emptyList() }

    companion object {
        private const val K_PAUSED = "paused"
        private const val K_APPS = "monitored_apps"
        private const val K_RULES = "custom_rules"

        /** Package names of apps people commonly get payment alerts from. The user can add/remove any installed app. */
        val KNOWN_APPS: Map<String, String> = linkedMapOf(
            "pk.com.telenor.phoenix" to "Easypaisa",
            "com.techlogix.mobilinkcustomer" to "JazzCash",
            "com.google.android.apps.messaging" to "Messages (bank SMS alerts)",
            "com.samsung.android.messaging" to "Samsung Messages (bank SMS alerts)",
        )
        /** Nothing is monitored until the user explicitly selects apps. */
        val DEFAULT_APPS: Set<String> = emptySet()
    }
}
