package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.TxnSource

/**
 * Extracts UPI payments from Google Pay / PhonePe / Paytm style notifications.
 * Notification text is usually cleaner than SMS ("You paid ₹250 to Swiggy").
 */
object NotificationParser {

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    /** package name -> app label */
    val PAYMENT_APPS: Map<String, String> = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.phonepe.app" to "PhonePe",
        "net.one97.paytm" to "Paytm",
        "com.dreamplug.androidapp" to "CRED",
        "in.org.npci.upiapp" to "BHIM",
        "com.naviapp" to "Navi",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.fampay.in" to "FamPay",
        "com.mobikwik_new" to "MobiKwik",
        "com.freecharge.android" to "Freecharge",
    )

    private val REJECTS = listOf(
        rx("""\botp\b|\bpasscode\b|\bverification\s+code\b"""),
        rx("""\brequest(?:ed|ing)?\b|\bcollect\b|\bpending\b|\bfailed\b|\bdeclined\b|\bunsuccessful\b|\bcancelled\b|\bcanceled\b|\bexpired\b|\bdue\b|\breminder\b|\bscheduled\b"""),
        rx("""\b(?:offer|offers|win|reward|cashback\s+offer|refer|invite|scratch\s*card|spin\s+the\s+wheel|loan|apply\s+now)\b"""),
    )

    private val AMOUNT = rx("""(?:₹|Rs\.?|INR)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")

    private val CREDIT_HINT = rx("""\b(?:received|credited|refunded|refund|cashback|reversed)\b""")
    private val DEBIT_HINT = rx("""\b(?:paid|sent|payment\s+of|payment\s+successful|payment\s+to|debited|spent|transferred)\b""")

    private const val NAME_STOP = """(?=\s+(?:using|via|from|through|is|was|has|successful|successfully|for|with|on|to|into|and|reference|ref|txn|upi)\b|[.,!?\n]|$)"""

    private val DEBIT_NAME_PATTERNS = listOf(
        rx("""\b(?:paid|sent|transferred)\s+(?:(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s+)?to\s+(.+?)$NAME_STOP"""),
        rx("""\bpayment\s+of\s+(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s+to\s+(.+?)$NAME_STOP"""),
        rx("""\b(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s+paid\s+to\s+(.+?)$NAME_STOP"""),
        rx("""\bpaid\s+to\s+(.+?)$NAME_STOP"""),
        rx("""\bsent\s+to\s+(.+?)$NAME_STOP"""),
    )

    private val CREDIT_NAME_PATTERNS = listOf(
        rx("""\b(?:received|refund(?:ed)?|cashback|credit(?:ed)?)\s+(?:(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s+)?(?:of\s+(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s+)?from\s+(.+?)$NAME_STOP"""),
        rx("""\bfrom\s+(.+?)$NAME_STOP"""),
    )

    private val VPA = rx("""(?<![A-Za-z0-9._%+-])([A-Za-z0-9][A-Za-z0-9._-]{1,40}@[A-Za-z][A-Za-z0-9]{1,24})(?![A-Za-z0-9])""")

    fun parse(pkg: String, title: String, text: String, ts: Long, appLabel: String? = null): ParsedTxn? {
        val app = appLabel ?: PAYMENT_APPS[pkg] ?: return null
        val full = listOf(title.trim(), text.trim()).filter { it.isNotEmpty() }.joinToString(" — ")
        if (full.length < 6) return null
        if (REJECTS.any { it.containsMatchIn(full) }) return null

        val amountPaise = AMOUNT.findAll(full).firstNotNullOfOrNull { Amounts.parsePaise(it.groupValues[1]) } ?: return null

        val creditPos = CREDIT_HINT.find(full)?.range?.first
        val debitPos = DEBIT_HINT.find(full)?.range?.first
        val direction = when {
            creditPos == null && debitPos == null -> return null
            creditPos == null -> Direction.DEBIT
            debitPos == null -> Direction.CREDIT
            creditPos <= debitPos -> Direction.CREDIT
            else -> Direction.DEBIT
        }

        val patterns = if (direction == Direction.DEBIT) DEBIT_NAME_PATTERNS else CREDIT_NAME_PATTERNS
        var name: String? = null
        for (p in patterns) {
            for (m in p.findAll(full)) {
                val cleaned = cleanName(m.groupValues[1])
                if (cleaned != null) {
                    name = cleaned
                    break
                }
            }
            if (name != null) break
        }
        val vpa = VPA.find(full)?.groupValues?.get(1)?.lowercase()
        val counterparty = name ?: vpa?.let { Text.displayNameFromVpa(it) } ?: "Unknown"

        return ParsedTxn(
            direction = direction,
            amountPaise = amountPaise,
            ts = ts,
            counterparty = counterparty,
            vpa = vpa,
            refId = null,
            via = app,
            source = TxnSource.NOTIF,
            rawText = full,
            fingerprint = Fingerprints.notification(pkg, title, text, ts),
        )
    }

    private fun cleanName(raw: String): String? {
        var s = raw.trim().trim('.', ',', '!', '?', '-', ':', ';', '"', '\'')
        s = s.replace(Regex("""\s+"""), " ").trim()
        if (s.length < 2) return null
        if (s.contains('@')) return null
        val lower = s.lowercase()
        if (lower in BAD_NAMES) return null
        if (lower.startsWith("your ") || lower.startsWith("the ")) return null
        return Text.smartTitle(s)
    }

    private val BAD_NAMES = setOf(
        "unknown", "upi", "vpa", "bank", "account", "successful", "successfully", "payment",
        "money", "amount", "rs", "inr", "google pay", "phonepe", "paytm", "you", "yourself",
        "a", "an", "the", "it", "this", "that",
    )
}
