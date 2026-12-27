package com.ashishranjan.spendlens.engine

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Currency and date formatting (Indian digit grouping). */
object Format {

    /** 12345678 -> "1,23,456". Works for negatives too. */
    fun groupIndian(value: Long): String {
        val negative = value < 0
        val digits = abs(value).toString()
        val grouped = if (digits.length <= 3) digits else {
            val last3 = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val groups = ArrayList<String>()
            var end = rest.length
            while (end > 0) {
                val start = maxOf(0, end - 2)
                groups.add(rest.substring(start, end))
                end = start
            }
            groups.asReversed().joinToString(",") + "," + last3
        }
        return if (negative) "-$grouped" else grouped
    }

    /** 25000 paise -> "₹250"; 1234567 paise -> "₹12,346". */
    fun inr(paise: Long, showPaise: Boolean = false): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val sign = if (negative) "-" else ""
        return if (showPaise && absPaise % 100 != 0L) {
            val rupees = absPaise / 100
            val fraction = (absPaise % 100).toString().padStart(2, '0')
            "$sign₹${groupIndian(rupees)}.$fraction"
        } else {
            val rupees = (absPaise + 50) / 100
            "$sign₹${groupIndian(rupees)}"
        }
    }

    /** 1234567 paise -> "₹12.3k"; 500000000 paise -> "₹50L". Used on charts. */
    fun compactInr(paise: Long): String {
        val rupees = abs(paise) / 100.0
        val sign = if (paise < 0) "-" else ""
        return when {
            rupees >= 10_000_000 -> "$sign₹${trimZero("%.1f".format(rupees / 10_000_000))}Cr"
            rupees >= 100_000 -> "$sign₹${trimZero("%.1f".format(rupees / 100_000))}L"
            rupees >= 1_000 -> "$sign₹${trimZero("%.1f".format(rupees / 1_000))}k"
            else -> "$sign₹${rupees.roundToLong()}"
        }
    }

    private fun trimZero(s: String): String = s.removeSuffix(".0")

    fun monthName(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    fun monthShort(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))

    fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
    }

    fun dateTime(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ts).atZone(zone)
            .format(DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH))

    fun time(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ts).atZone(zone)
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))

    fun date(ts: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
}
