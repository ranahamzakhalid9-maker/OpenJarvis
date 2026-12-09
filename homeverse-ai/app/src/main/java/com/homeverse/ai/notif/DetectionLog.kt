package com.homeverse.ai.notif

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LogEntry(
    val time: Long,
    val pkg: String,
    val label: String,
    val monitored: Boolean,
    val title: String,
    val text: String,
    val result: String,
)

/**
 * In-memory only (cleared when the app process ends, never written to disk) so you can see what a
 * payment app really sends and why a message was or was not detected. Text of apps you did not
 * select is never read, even in learning mode — only the package name is listed.
 */
object DetectionLog {
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries

    /** When on, notifications from non-selected apps are listed by package name only (no content). */
    val learning = MutableStateFlow(false)

    fun add(e: LogEntry) {
        val rest = if (!e.monitored) _entries.value.filterNot { it.pkg == e.pkg && !it.monitored } else _entries.value
        _entries.value = (listOf(e) + rest).take(40)
    }

    fun clear() { _entries.value = emptyList() }
}

fun Outcome.describe(): String = when (this) {
    is Outcome.Ignored -> "Ignored — $reason"
    is Outcome.Prompted -> "DETECTED → confirmation sent ($summary)"
    Outcome.Duplicate -> "Duplicate — already recorded"
    Outcome.Paused -> "Detection is paused"
    Outcome.NotMonitored -> "App not selected"
}
