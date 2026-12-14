package com.ennis.fittrack.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ennis.fittrack.data.WeightUnit
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Formatting helpers. Every weight passed in is in lbs (how it's stored);
 * the output is in whichever [unit] the user picked.
 */
object Format {
    private val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val numFmt = NumberFormat.getIntegerInstance(Locale.getDefault())

    /** Current display unit. It's Compose state, so every screen redraws when it changes. */
    var unit by mutableStateOf(WeightUnit.LBS)

    /** "lbs" or "kg" */
    val unitLabel: String get() = unit.label

    fun date(millis: Long): String = dateFmt.format(Date(millis))

    /** Stored lbs -> number in the display unit. */
    fun convert(lbs: Double): Double = lbs * unit.perLb

    /** Number typed in the display unit -> lbs for storage. */
    fun toLbs(value: Double): Double = value / unit.perLb

    /** 135.0 -> "135", 132.5 -> "132.5" (in the display unit, to 0.1) */
    fun weight(lbs: Double): String {
        val w = Math.round(convert(lbs) * 10) / 10.0
        return if (w % 1.0 == 0.0) w.toLong().toString() else String.format(Locale.getDefault(), "%.1f", w)
    }

    /** Like [weight] but always with a "." decimal, for putting back into a text field. Blank for 0. */
    fun weightInput(lbs: Double): String {
        if (lbs == 0.0) return ""
        val w = Math.round(convert(lbs) * 10) / 10.0
        return if (w % 1.0 == 0.0) w.toLong().toString() else w.toString()
    }

    /** Rounded to a whole number in the display unit, e.g. for estimated 1RM. */
    fun whole(lbs: Double): String = convert(lbs).roundToInt().toString()

    fun volume(lbs: Double): String = numFmt.format(convert(lbs).roundToLong())
}
