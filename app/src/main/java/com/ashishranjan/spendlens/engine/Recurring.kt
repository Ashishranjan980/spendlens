package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Finds monthly-ish payments: rent, maid, subscriptions, SIPs.
 * Very conservative: at least two payments, ~monthly intervals and similar amounts.
 */
object Recurring {

    data class Pattern(
        val nameKey: String,
        val label: String,
        val movement: Movement,
        val category: String,
        val amountPaise: Long,
        val count: Int,
        val lastDate: LocalDate,
    )

    data class Guess(val nameKey: String, val category: String, val confidence: Double)

    private fun monthlyPattern(txns: List<Txn>, zone: ZoneId): Pattern? {
        if (txns.size < 2) return null
        val sorted = txns.sortedBy { it.ts }
        val dates = sorted.map { Instant.ofEpochMilli(it.ts).atZone(zone).toLocalDate() }
        // consecutive gaps must look monthly
        for (i in 1 until dates.size) {
            val gap = dates[i].toEpochDay() - dates[i - 1].toEpochDay()
            if (gap !in 24..40) return null
        }
        val amounts = sorted.map { it.amountPaise }.sorted()
        val median = if (amounts.size % 2 == 1) amounts[amounts.size / 2]
        else (amounts[amounts.size / 2 - 1] + amounts[amounts.size / 2]) / 2
        val tolerance = maxOf(median * 12 / 100, 1000L)
        if (amounts.any { abs(it - median) > tolerance }) return null

        val latest = sorted.last()
        val key = Text.ruleNameKey(latest.counterparty) ?: return null
        return Pattern(
            nameKey = key,
            label = latest.counterparty,
            movement = latest.movement,
            category = latest.category,
            amountPaise = median,
            count = sorted.size,
            lastDate = dates.last(),
        )
    }

    /** Recurring payments for the "Recurring commitments" card. */
    fun detectCommitments(txns: List<Txn>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Pattern> {
        val from = today.minusDays(120)
        val recent = txns.filter {
            it.direction == Direction.DEBIT &&
                (it.movement == Movement.EXPENSE || it.movement == Movement.INVESTMENT) &&
                !Text.isGenericName(it.counterparty) &&
                Format.date(it.ts, zone) >= from
        }
        return recent.groupBy { Text.ruleNameKey(it.counterparty) ?: "" }
            .filter { it.key.isNotEmpty() }
            .mapNotNull { (_, group) ->
                val p = monthlyPattern(group, zone) ?: return@mapNotNull null
                if (p.lastDate < today.minusDays(45)) null else p
            }
            .sortedByDescending { it.amountPaise }
    }

    /**
     * Pending "looks monthly" transactions (rent / household help) that haven't been
     * categorised by the dictionary or the user. Returns key -> suggested category.
     */
    fun pendingGuesses(txns: List<Txn>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Map<String, Guess> {
        val candidates = txns.filter {
            it.direction == Direction.DEBIT && it.movement == Movement.EXPENSE &&
                !Text.isGenericName(it.counterparty) &&
                it.categorySource in setOf(CategorySource.NONE, CategorySource.BEHAVIOR)
        }
        val out = HashMap<String, Guess>()
        candidates.groupBy { Text.ruleNameKey(it.counterparty) ?: "" }
            .filter { it.key.isNotEmpty() }
            .forEach { (key, group) ->
                val p = monthlyPattern(group, zone) ?: return@forEach
                if (p.count < 2) return@forEach
                if (p.amountPaise < 40_000) return@forEach // below ₹400: not rent/maid territory
                if (p.lastDate < today.minusDays(45)) return@forEach
                val category = if (p.amountPaise >= 200_000) Cats.RENT else Cats.HOUSEHOLD
                out[key] = Guess(key, category, if (p.amountPaise >= 200_000) 0.65 else 0.55)
            }
        return out
    }
}
