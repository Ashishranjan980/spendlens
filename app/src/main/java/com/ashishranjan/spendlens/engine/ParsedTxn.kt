package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.TxnSource
import java.math.BigDecimal
import java.math.RoundingMode

/** A transaction extracted from an SMS or a notification, before categorisation. */
data class ParsedTxn(
    val direction: Direction,
    val amountPaise: Long,
    val ts: Long,
    val counterparty: String,
    val vpa: String?,
    val refId: String?,
    val via: String?,
    val source: TxnSource,
    val rawText: String,
    val fingerprint: String,
)

internal object Amounts {
    private const val MIN_PAISE = 100L // ₹1
    private const val MAX_PAISE = 50_000_000_000L // ₹50 crore

    /** "1,234.50" -> 123450; returns null for junk/out-of-range values. */
    fun parsePaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            val paise = BigDecimal(cleaned)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (paise < MIN_PAISE || paise > MAX_PAISE) null else paise
        } catch (_: Exception) {
            null
        }
    }
}

internal object Fingerprints {
    fun sms(sender: String, body: String, ts: Long): String =
        "sms:" + Text.sha1("$sender|$body|${ts / 1000}")

    fun notification(pkg: String, title: String, text: String, ts: Long): String =
        "notif:" + Text.sha1("$pkg|$title|$text|${ts / 1000}")
}
