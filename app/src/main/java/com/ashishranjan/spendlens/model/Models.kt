package com.ashishranjan.spendlens.model

enum class Direction { DEBIT, CREDIT }

enum class TxnSource { SMS, NOTIF, MANUAL }

/** What kind of money movement this is. Only EXPENSE counts as regular monthly spending. */
enum class Movement {
    EXPENSE,
    ONE_TIME,
    INCOME,
    TRANSFER,
    INVESTMENT,
    REFUND,
}

enum class CategorySource {
    /** The user confirmed or picked it. */
    USER,
    /** A saved rule from an earlier correction. */
    RULE,
    /** Merchant / brand dictionary. */
    DICT,
    /** Detected monthly pattern (rent, maid, subscriptions). */
    RECURRING,
    /** Amount + time-of-day guess. */
    BEHAVIOR,
    /** No idea yet. */
    NONE,
}

data class Txn(
    val id: Long = 0,
    val fingerprint: String,
    val direction: Direction,
    val amountPaise: Long,
    val ts: Long,
    val counterparty: String,
    val vpa: String? = null,
    val refId: String? = null,
    /** Bank name or payment app (HDFC, Google Pay, ...). */
    val via: String? = null,
    val source: TxnSource,
    val rawText: String,
    val movement: Movement,
    val category: String,
    val categorySource: CategorySource,
    val confidence: Double,
    val needsReview: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
)

data class Rule(
    val id: Long = 0,
    /** Normalised counterparty name, e.g. "swiggy", "rahul sharma". */
    val nameKey: String?,
    val vpa: String?,
    val movement: Movement,
    val category: String,
    /** Human friendly label shown in Settings. */
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class Classification(
    val movement: Movement,
    val category: String,
    val categorySource: CategorySource,
    val confidence: Double,
    val needsReview: Boolean,
)

data class CategoryOption(
    val movement: Movement,
    val category: String,
    val label: String,
    val emoji: String,
)
