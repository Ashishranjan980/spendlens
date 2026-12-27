package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.TxnSource

/**
 * Extracts UPI / bank transactions from Indian bank SMS alerts.
 * Pure Kotlin so it can be unit-tested on the JVM.
 */
object SmsParser {

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    private val PERSONAL_NUMBER = Regex("""^\+?\d{10,13}$""")

    // Phrases that mean "not a completed transaction".
    private val REJECTS = listOf(
        rx("""\botp\b|\bpasscode\b|\bverification\s+code\b"""),
        rx("""\bwill\s+be\s+(?:debited|credited|deducted|charged)\b|\bshall\s+be\s+(?:debited|credited|deducted)\b|\bwould\s+be\s+(?:debited|credited)\b|\bto\s+be\s+(?:debited|credited)\b"""),
        rx("""\bis\s+(?:due|scheduled|pending)\b|\bdue\s+(?:on|by|date)\b|\b(?:payment|bill)\s+(?:is\s+)?due\b"""),
        rx("""\b(?:failed|declined|unsuccessful|insufficient|cancelled|canceled|expired|rejected|not\s+processed|unable\s+to\s+process)\b"""),
        rx("""\bcredit\s+limit\b|\bavailable\s+credit\s+limit\b|\blimit\s+increased\b|\bstatement\b|\bminimum\s+due\b|\btotal\s+due\b|\bbill\s+generated\b"""),
        rx("""\brequested\b|\b(?:payment|collect)\s+request\b|\brequest\s+(?:of|for)\b"""),
        rx("""\bget\s+(?:flat\s+|up\s+to\s+)?(?:rs\.?\s*|inr\s*|₹\s*)?[\d,]+\s*(?:cashback|off|discount|voucher|reward)|\bearn\s+(?:up\s+to\s+)?(?:rs\.?\s*)?[\d,]+|\bwin\b|\blucky\s+draw\b|\bapply\s+now\b|\blimited\s+period\b"""),
    )

    private val CREDIT_CARD_PHRASE = rx("""\bcredit\s*card\b""")
    private val DEBIT_CARD_PHRASE = rx("""\bdebit\s*card\b""")
    private val DEBIT_VERB = rx("""\b(?:debited|debit|spent|paid|sent|withdrawn|deducted|transferred|trf\s+to)\b""")
    private val CREDIT_VERB = rx("""\b(?:credited|credit|received|refunded|reversed|deposited)\b""")

    private val AMOUNT_CURRENCY = rx("""(?:Rs\.?|INR|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val AMOUNT_AFTER_VERB = rx(
        """\b(?:debited|credited|spent|paid|sent|received|withdrawn|deducted|deposited|transferred)(?:\s+(?:by|of|for|with))?\s*(?:Rs\.?|INR|₹)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )

    private val VPA = rx("""(?<![A-Za-z0-9._%+-])([A-Za-z0-9][A-Za-z0-9._-]{1,40}@[A-Za-z][A-Za-z0-9]{1,24})(?![A-Za-z0-9])""")

    private const val STOP = """(?=\s+(?:on|via|using|through|from|vide|ref|refno|rrn|upi|txn|for|with|towards|a/c|acct|account|bank|dated|at|by|if|to|and)\b|\s*[.,;:()\[\]@]|\s*$)"""

    private val DEBIT_NAME_PATTERNS = listOf(
        rx("""\b(?:trf\s+to|transferred\s+to|sent\s+to|paid\s+to|payment\s+to|towards)\s+(?!(?:VPA|UPI|A/c|Acct|Account)\b)([A-Za-z0-9][A-Za-z0-9&.'* -]{1,45}?)$STOP"""),
        rx("""\bto\s+(?!(?:VPA|UPI|A/c|Acct|Account|the|your|a)\b)([A-Za-z0-9][A-Za-z0-9&.'* -]{1,45}?)$STOP"""),
        rx("""\bat\s+(?!(?:[0-9]|the|your|a)\b)([A-Za-z0-9][A-Za-z0-9&.'* -]{1,45}?)$STOP"""),
    )

    private val CREDIT_NAME_PATTERNS = listOf(
        rx("""\bfrom\s+(?!(?:VPA|UPI|A/c|Acct|Account|your|the|a|savings|current)\b)([A-Za-z0-9][A-Za-z0-9&.'* -]{1,45}?)$STOP"""),
    )

    private val BAD_NAMES = setOf(
        "vpa", "upi", "a/c", "acct", "account", "bank", "your", "you", "the", "rs", "inr",
        "via", "using", "through", "vide", "ref", "refno", "upi ref", "transaction", "txn",
        "payment", "sent", "paid", "trf", "transfer", "money", "amount", "avl bal",
        "available balance", "not", "and", "for", "with", "from", "to", "on", "at", "by",
        "a", "an", "cc", "dc", "no", "info", "alert",
    )

    private val REF = rx(
        """\b(?:UPI\s*Ref(?:erence)?(?:\s*(?:No\.?|Number|#))?|UPI\s*[:#]|Ref(?:erence)?(?:\s*(?:No\.?|Number|#))?|RRN|Refno|Txn\s*(?:ID|No\.?)?)\s*[:#.\-]?\s*([A-Za-z0-9]{6,25})\b"""
    )

    private val CONTEXT = rx(
        """\b(?:upi|vpa|a/c|acct|account|card|bank|trf|imps|neft|rtgs|txn|transaction|ref|refno|balance|avl\s+bal|wallet)\b"""
    )

    private val BANK_HINT = rx(
        """bank|hdfc|sbi|icici|axis|kotak|pnb|bob|canara|union|idfc|yes|indus|federal|rbl|bandhan|paytm|airtel|jio|au\s*small|saraswat|karnataka|hsbc|citi|dbs|amex|slice|utib|kkbk|baroda|fdrl|bkid|ucba|psib|kvbl|tmbl|ciub|sibl|karb|svcb|dcbl|esfb|ujvn|idib|cbin|jkb|sbm|fipb"""
    )

    // Ordered so more specific codes win (e.g. JIOPAY before JIO).
    private val BANK_CODES = listOf(
        "HDFC" to "HDFC Bank", "SBIINB" to "SBI", "SBI" to "SBI", "ICICI" to "ICICI Bank",
        "AXIS" to "Axis Bank", "UTIB" to "Axis Bank", "KOTAK" to "Kotak", "KKBK" to "Kotak",
        "PNB" to "Punjab National Bank", "BARB" to "Bank of Baroda", "BOB" to "Bank of Baroda",
        "CANARA" to "Canara Bank", "CNRB" to "Canara Bank", "UNION" to "Union Bank",
        "UBIN" to "Union Bank", "IDFC" to "IDFC First Bank", "YES" to "Yes Bank",
        "INDUS" to "IndusInd Bank", "FEDERAL" to "Federal Bank", "FDRL" to "Federal Bank",
        "RBL" to "RBL Bank", "BANDHAN" to "Bandhan Bank", "AUBANK" to "AU Bank",
        "PAYTM" to "Paytm Bank", "PYTM" to "Paytm Bank", "AIRTEL" to "Airtel Bank",
        "JIOPAY" to "Jio Payments Bank", "JIO" to "Jio Payments Bank", "HSBC" to "HSBC",
        "CITI" to "Citibank", "DBS" to "DBS", "SARASWAT" to "Saraswat Bank",
        "KARNATAKA" to "Karnataka Bank", "SIBL" to "South Indian Bank", "CIUB" to "City Union Bank",
        "TMBL" to "Tamilnad Mercantile Bank", "KVBL" to "Karur Vysya Bank", "DCBL" to "DCB Bank",
        "ESFB" to "Equitas", "UJVN" to "Ujjivan", "JUPITER" to "Jupiter", "FIPB" to "Fi",
        "IDIB" to "Indian Bank", "CBIN" to "Central Bank", "JKB" to "J&K Bank", "SBM" to "SBM Bank",
        "AMEX" to "Amex", "SLICE" to "Slice", "BKID" to "Bank of India", "UCBA" to "UCO Bank",
        "PSIB" to "Punjab & Sind Bank",
    )

    fun bankFromSender(sender: String): String? {
        val upper = sender.uppercase()
        return BANK_CODES.firstOrNull { upper.contains(it.first) }?.second
    }

    private fun looksLikeBankSender(sender: String): Boolean = BANK_HINT.containsMatchIn(sender)

    fun parse(body: String, sender: String?, ts: Long): ParsedTxn? {
        val text = body.trim()
        if (text.length < 10) return null

        val senderStr = sender.orEmpty().trim()
        // Personal mobile numbers are never bank alert senders.
        if (PERSONAL_NUMBER.matches(senderStr)) return null
        if (REJECTS.any { it.containsMatchIn(text) }) return null

        val direction = detectDirection(text) ?: return null
        val amountPaise = detectAmount(text) ?: return null

        val bank = bankFromSender(senderStr)
        if (bank == null && !looksLikeBankSender(senderStr) && !CONTEXT.containsMatchIn(text)) return null

        val vpa = VPA.find(text)?.groupValues?.get(1)?.lowercase()
        val patterns = if (direction == Direction.DEBIT) DEBIT_NAME_PATTERNS else CREDIT_NAME_PATTERNS
        var name: String? = null
        for (p in patterns) {
            val candidate = p.find(text)?.groupValues?.get(1)
            val cleaned = candidate?.let { cleanName(it) }
            if (cleaned != null) {
                name = cleaned
                break
            }
        }
        val counterparty = name
            ?: vpa?.let { Text.displayNameFromVpa(it) }
            ?: "Unknown"

        val ref = REF.find(text)?.groupValues?.get(1)?.trimEnd('.', ',', ';', ')')

        return ParsedTxn(
            direction = direction,
            amountPaise = amountPaise,
            ts = ts,
            counterparty = counterparty,
            vpa = vpa,
            refId = ref,
            via = bank,
            source = TxnSource.SMS,
            rawText = text,
            fingerprint = Fingerprints.sms(senderStr, text, ts),
        )
    }

    private fun detectDirection(text: String): Direction? {
        // "Credit Card" / "Debit Card" are product names, not transaction directions.
        val neutral = CREDIT_CARD_PHRASE.replace(DEBIT_CARD_PHRASE.replace(text, "dc"), "cc")
        val debitAt = DEBIT_VERB.find(neutral)?.range?.first
        val creditAt = CREDIT_VERB.find(neutral)?.range?.first
        return when {
            debitAt == null && creditAt == null -> null
            creditAt == null -> Direction.DEBIT
            debitAt == null -> Direction.CREDIT
            debitAt <= creditAt -> Direction.DEBIT
            else -> Direction.CREDIT
        }
    }

    private fun detectAmount(text: String): Long? {
        AMOUNT_CURRENCY.findAll(text).forEach { m ->
            val paise = Amounts.parsePaise(m.groupValues[1])
            if (paise != null) return paise
        }
        AMOUNT_AFTER_VERB.findAll(text).forEach { m ->
            val after = text.substring(m.range.last + 1).take(12)
            if (Regex("""^\s*points?\b""", RegexOption.IGNORE_CASE).containsMatchIn(after)) return@forEach
            val paise = Amounts.parsePaise(m.groupValues[1])
            if (paise != null) return paise
        }
        return null
    }

    private fun cleanName(raw: String): String? {
        var s = raw.trim().trim('.', ',', '-', ';', ':', '\'', '"')
        s = s.replace(Regex("""\s+"""), " ")
        s = s.replace(Regex("""^(?:m/s|ms)\.?\s+""", RegexOption.IGNORE_CASE), "").trim()
        if (s.length < 2) return null
        if (s.contains('@')) return null
        if (s.all { it.isDigit() }) return null
        val lower = s.lowercase()
        if (lower in BAD_NAMES) return null
        if (lower.startsWith("rs ") || lower.startsWith("rs.") || lower.startsWith("inr") || lower.startsWith("₹")) return null
        return Text.smartTitle(s)
    }
}
