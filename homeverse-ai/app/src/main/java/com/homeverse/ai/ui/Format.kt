package com.homeverse.ai.ui

import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

fun fmtDate(millis: Long): String = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).format(Date(millis))
fun fmtDateShort(millis: Long): String = SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH).format(Date(millis))
fun fmtMonth(m: YearMonth): String = m.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + m.year
