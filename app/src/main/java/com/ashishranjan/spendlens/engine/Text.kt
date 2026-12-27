package com.ashishranjan.spendlens.engine

import java.security.MessageDigest

/** Text helpers shared by the parsers, categoriser and rules. */
object Text {

    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val TOKEN_SPLIT = Regex("[^a-z0-9]+")

    private val GENERIC_NAME_KEYS = setOf(
        "unknown", "qr merchant", "upi merchant", "merchant", "upi", "vpa",
        "cash", "bank", "qr", "upi user", "others",
    )

    /** Lowercase, punctuation-free key used to match rules and group counterparties. */
    fun normalizeKey(raw: String): String =
        raw.lowercase().replace(NON_ALNUM, " ").trim().replace(Regex(" +"), " ")

    fun tokens(raw: String): List<String> =
        raw.lowercase().split(TOKEN_SPLIT).filter { it.isNotEmpty() }

    /**
     * Key used for saving a personal rule. Returns null for placeholder names
     * ("QR Merchant", "Unknown", ...) that shouldn't become shared rules.
     */
    fun ruleNameKey(name: String?): String? {
        val key = normalizeKey(name.orEmpty())
        if (key.length < 2) return null
        if (key in GENERIC_NAME_KEYS) return null
        if (key.all { it.isDigit() }) return null
        return key
    }

    fun isGenericName(name: String?): Boolean {
        val key = normalizeKey(name.orEmpty())
        return key.isBlank() || key in GENERIC_NAME_KEYS
    }

    private val KNOWN_ACRONYMS = setOf(
        "HDFC", "SBI", "ICICI", "KFC", "PVR", "INOX", "CTR", "MTR", "A2B", "LIC",
        "BESCOM", "BWSSB", "IRCTC", "BMTC", "KSRTC", "HSBC", "PNB", "IDFC", "RBL",
        "DBS", "CUB", "TMB", "UPI", "ATM", "OYO", "IKEA", "DMART", "NEFT", "IMPS",
        "RTGS", "SIP", "EMI", "GST", "TDS", "ATM", "BMRCL", "BBMP", "ACT", "ZEE5",
        "AIRTEL", "JIO", "BSNL", "VI", "HP", "BPCL", "IOCL", "HPCL", "LIC",
    )

    /** "SWIGGY" -> "Swiggy", "KRISHNA TIFFIN" -> "Krishna Tiffin"; mixed case is kept. */
    fun smartTitle(raw: String): String {
        val t = raw.trim().replace(Regex("\\s+"), " ")
        if (t.isEmpty()) return t
        val upperCount = t.count { it.isUpperCase() }
        val lowerCount = t.count { it.isLowerCase() }
        if (lowerCount > 0 && upperCount > 0) return t // already mixed case
        if (upperCount == 0) return t.replaceFirstChar { it.uppercaseChar() }
        return t.split(" ").joinToString(" ") { word ->
            val cleaned = word.trim('.', ',', '-', '\'', '&')
            when {
                cleaned.uppercase() in KNOWN_ACRONYMS -> word.uppercase()
                cleaned.isEmpty() -> word
                else -> word.lowercase().replaceFirstChar { it.uppercaseChar() }
            }
        }
    }

    /** Derive a human-ish name from a VPA handle, e.g. swiggy@icici -> "Swiggy". */
    fun displayNameFromVpa(vpa: String): String {
        val local = vpa.substringBefore('@').lowercase()
        if (local.startsWith("paytmqr") || local.startsWith("bharatpe") ||
            local.startsWith("phonepe") || local.startsWith("qr") && local.length > 6
        ) return "QR Merchant"
        if (local.all { it.isDigit() }) return "UPI User"
        val withoutDigits = local.replace(Regex("[0-9]+"), " ")
        val words = withoutDigits.split(Regex("[._\\-\\s]+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "UPI User"
        return words.joinToString(" ") { w ->
            when (w.uppercase()) {
                in KNOWN_ACRONYMS -> w.uppercase()
                else -> w.replaceFirstChar { it.uppercaseChar() }
            }
        }.take(40)
    }

    /** SHA-1 hex digest used for stable fingerprints. */
    fun sha1(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
