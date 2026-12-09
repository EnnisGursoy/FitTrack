package com.ennis.fittrack.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Format {
    private val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val numFmt = NumberFormat.getIntegerInstance(Locale.getDefault())

    fun date(millis: Long): String = dateFmt.format(Date(millis))

    /** 135.0 -> "135", 132.5 -> "132.5" */
    fun weight(w: Double): String =
        if (w % 1.0 == 0.0) w.toInt().toString() else String.format(Locale.getDefault(), "%.1f", w)

    fun volume(v: Double): String = numFmt.format(v.toLong())
}
