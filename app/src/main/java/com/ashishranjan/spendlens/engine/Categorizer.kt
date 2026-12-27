package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.CategoryCatalog
import com.ashishranjan.spendlens.model.CategoryOption
import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Classification
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Rule
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/**
 * Pure categorisation engine. Order of trust:
 * 1. your saved rules
 * 2. brand / merchant dictionary
 * 3. monthly / time-of-day guesses (always sent to the inbox for a quick confirm)
 */
object Categorizer {

    private val REFUND_WORDS = Regex(
        """\b(?:refund|refunded|cashback|reversal|reversed|chargeback)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val SALARY_WORDS = Regex(
        """\b(?:salary|sal|payroll|stipend)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val INCOME_WORDS = Regex(
        """\b(?:interest|int\.?\s*pd|dividend|maturity|bonus)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val COMPANY_WORDS = setOf(
        "ltd", "limited", "pvt", "private", "llp", "inc", "corp", "corporation",
        "technologies", "technology", "tech", "solutions", "services", "systems",
        "software", "labs", "enterprises", "industries", "global", "consulting",
        "company", "co", "bank", "finance", "capital", "holdings", "infotech",
        "analytics", "media", "communications", "international", "exports", "imports",
    )

    data class TxnDraft(
        val direction: Direction,
        val amountPaise: Long,
        val ts: Long,
        val counterparty: String,
        val vpa: String?,
        val rawText: String,
    )

    fun draftOf(txn: com.ashishranjan.spendlens.model.Txn) = TxnDraft(
        txn.direction, txn.amountPaise, txn.ts, txn.counterparty, txn.vpa, txn.rawText,
    )

    fun categorize(draft: TxnDraft, rules: List<Rule>, zone: ZoneId = ZoneId.systemDefault()): Classification {
        val nameKey = Text.ruleNameKey(draft.counterparty)
        val vpa = draft.vpa?.lowercase()?.trim()?.takeIf { it.isNotEmpty() }

        findRule(rules, nameKey, vpa)?.let { rule ->
            return Classification(rule.movement, rule.category, CategorySource.RULE, 1.0, needsReview = false)
        }

        return if (draft.direction == Direction.CREDIT) categorizeCredit(draft) else categorizeDebit(draft, zone)
    }

    fun findRule(rules: List<Rule>, nameKey: String?, vpa: String?): Rule? {
        if (nameKey != null) {
            rules.firstOrNull { it.nameKey != null && it.nameKey == nameKey }?.let { return it }
        }
        if (vpa != null) {
            rules.firstOrNull { it.vpa != null && it.vpa == vpa }?.let { return it }
        }
        return null
    }

    private fun categorizeCredit(d: TxnDraft): Classification {
        val text = d.rawText + " " + d.counterparty
        if (REFUND_WORDS.containsMatchIn(text)) {
            return Classification(Movement.REFUND, Cats.REFUND, CategorySource.DICT, 0.9, needsReview = false)
        }
        if (SALARY_WORDS.containsMatchIn(text) || INCOME_WORDS.containsMatchIn(text)) {
            return Classification(Movement.INCOME, Cats.INCOME, CategorySource.DICT, 0.9, needsReview = false)
        }
        val tokens = Text.tokens(d.counterparty + " " + (d.vpa?.substringBefore('@') ?: ""))
        if (tokens.any { it in COMPANY_WORDS }) {
            // Looks like a company paid you: probably salary / reimbursement.
            return Classification(Movement.INCOME, Cats.INCOME, CategorySource.NONE, 0.45, needsReview = true)
        }
        // Unknown credits from people are usually settlements, not income.
        return Classification(Movement.TRANSFER, Cats.TRANSFER, CategorySource.NONE, 0.3, needsReview = true)
    }

    private fun categorizeDebit(d: TxnDraft, zone: ZoneId): Classification {
        MerchantDictionary.lookup(d.counterparty, d.vpa, d.rawText)?.let { hit ->
            return Classification(hit.movement, hit.category, CategorySource.DICT, hit.confidence, needsReview = false)
        }

        val zdt = Instant.ofEpochMilli(d.ts).atZone(zone)
        val hour = zdt.hour
        val dayOfWeek = zdt.dayOfWeek
        val weekend = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
        val amount = d.amountPaise
        val dayOfMonth = zdt.dayOfMonth

        // Monthly rent paid to a person's VPA / name early in the month.
        if (amount >= 300_000 && dayOfMonth <= 10) {
            return Classification(Movement.EXPENSE, Cats.RENT, CategorySource.BEHAVIOR, 0.4, needsReview = true)
        }

        // Time + amount fingerprint. Only a gentle guess; it always lands in the inbox.
        val food = when {
            hour in 7..10 && amount in 2_000..20_000 -> 0.45      // chai / breakfast
            hour in 11..15 && amount in 8_000..60_000 -> 0.45     // lunch
            hour in 16..18 && amount in 2_000..15_000 -> 0.35     // evening tea / snacks
            hour in 19..23 && amount in 20_000..120_000 -> 0.38   // dinner / eating out
            weekend && hour in 12..23 && amount in 20_000..120_000 -> 0.35
            else -> 0.0
        }
        if (food > 0.0) {
            return Classification(Movement.EXPENSE, Cats.FOOD, CategorySource.BEHAVIOR, food, needsReview = true)
        }

        return Classification(Movement.EXPENSE, Cats.OTHER, CategorySource.NONE, 0.1, needsReview = true)
    }

    /**
     * A few quick alternatives shown as one-tap chips in the inbox.
     * Excludes the category the transaction currently has.
     */
    fun alternatives(direction: Direction, amountPaise: Long, currentMovement: Movement, currentCategory: String, counterparty: String): List<CategoryOption> {
        fun opt(m: Movement, c: String) = CategoryCatalog.optionFor(m, c)
        val current = currentMovement to currentCategory
        val candidates: List<CategoryOption> = if (direction == Direction.CREDIT) {
            listOf(opt(Movement.INCOME, Cats.INCOME), opt(Movement.TRANSFER, Cats.TRANSFER), opt(Movement.REFUND, Cats.REFUND))
        } else if (counterparty.equals("QR Merchant", ignoreCase = true) || Text.isGenericName(counterparty)) {
            listOf(
                opt(Movement.EXPENSE, Cats.GROCERIES),
                opt(Movement.EXPENSE, Cats.FOOD),
                opt(Movement.EXPENSE, Cats.TRANSPORT),
                opt(Movement.EXPENSE, Cats.SHOPPING),
                opt(Movement.TRANSFER, Cats.TRANSFER),
            )
        } else {
            buildList {
                add(opt(Movement.TRANSFER, Cats.TRANSFER))
                add(opt(Movement.EXPENSE, Cats.FAMILY))
                if (currentCategory != Cats.FOOD) add(opt(Movement.EXPENSE, Cats.FOOD))
                if (amountPaise >= 150_000) add(opt(Movement.ONE_TIME, Cats.SETUP))
                add(opt(Movement.EXPENSE, Cats.OTHER))
            }
        }
        return candidates
            .filter { it.movement != current.first || it.category != current.second }
            .distinctBy { it.movement to it.category }
            .take(4)
    }
}
