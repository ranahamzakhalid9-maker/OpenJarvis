package com.homeverse.ai.notif

import android.content.Context
import com.homeverse.ai.data.DetectResult
import com.homeverse.ai.data.Prefs
import com.homeverse.ai.data.Repository
import com.homeverse.core.NotificationParser
import com.homeverse.core.ParseResult
import com.homeverse.core.RawNotification

/** What happened to one notification; the simulator shows this so detection is verifiable. */
sealed class Outcome {
    data class Ignored(val reason: String) : Outcome()
    data class Prompted(val summary: String) : Outcome()
    object Duplicate : Outcome()
    object Paused : Outcome()
    object NotMonitored : Outcome()
}

class DetectionProcessor(private val ctx: Context, private val repo: Repository, private val prefs: Prefs) {

    /**
     * @param simulated true for the in-app simulator: skips the monitored-app filter (the notification
     * did not come from a real app) but still goes through parsing, dedupe, storage and the popup.
     */
    suspend fun process(raw: RawNotification, simulated: Boolean = false): Outcome {
        if (prefs.paused.value) return Outcome.Paused
        if (!simulated && raw.packageName !in prefs.monitored.value) return Outcome.NotMonitored

        return when (val r = NotificationParser(prefs.parserRules()).parse(raw)) {
            is ParseResult.Ignored -> Outcome.Ignored(r.reason)
            is ParseResult.Detected -> when (val d = repo.registerDetection(r.tx)) {
                is DetectResult.Duplicate -> Outcome.Duplicate
                is DetectResult.Created -> {
                    NotificationHelper.showDetected(ctx, d.item)
                    Outcome.Prompted("${d.item.kind} ${d.item.amountMinor / 100.0} via ${r.tx.ruleName}")
                }
            }
        }
    }
}
