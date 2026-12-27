package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToLong

/** Pure monthly calculations powering the dashboard. */
object Analytics {

    data class CategorySlice(val category: String, val amountPaise: Long, val count: Int, val fraction: Float)

    data class MerchantSlice(val name: String, val amountPaise: Long, val count: Int)

    data class MonthPoint(val month: YearMonth, val spendPaise: Long)

    data class BudgetStatus(
        val remainingPaise: Long,
        val perDayPaise: Long,
        val daysLeft: Int,
        val fractionUsed: Float,
        val overByPaise: Long,
    )

    data class Summary(
        val month: YearMonth,
        val spendPaise: Long,
        val oneTimePaise: Long,
        val incomePaise: Long,
        val refundPaise: Long,
        val investmentPaise: Long,
        val transferPaise: Long,
        val expenseCount: Int,
        val categories: List<CategorySlice>,
        val topMerchants: List<MerchantSlice>,
        val previousSpendPaise: Long,
        val deltaPercent: Float?,
        val projectedPaise: Long?,
        val isCurrentMonth: Boolean,
        val isPastMonth: Boolean,
        val daysElapsed: Int,
        val daysInMonth: Int,
    )

    private fun monthOf(t: Txn, zone: ZoneId): YearMonth = YearMonth.from(Format.date(t.ts, zone))

    private fun isSpend(t: Txn): Boolean = t.movement == Movement.EXPENSE && t.direction == Direction.DEBIT

    fun summary(
        txns: List<Txn>,
        month: YearMonth,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Summary {
        val currentMonth = YearMonth.from(today)
        val isCurrent = month == currentMonth
        val isPast = month < currentMonth

        val monthTxns = txns.filter { monthOf(it, zone) == month }
        val visible = if (isCurrent) {
            monthTxns.filter { Format.date(it.ts, zone).dayOfMonth <= today.dayOfMonth }
        } else monthTxns

        val spends = visible.filter(::isSpend)
        val spendPaise = spends.sumOf { it.amountPaise }

        val categories = spends.groupBy { it.category }
            .map { (cat, list) ->
                val amount = list.sumOf { it.amountPaise }
                CategorySlice(
                    category = cat,
                    amountPaise = amount,
                    count = list.size,
                    fraction = if (spendPaise > 0) amount.toFloat() / spendPaise else 0f,
                )
            }
            .sortedByDescending { it.amountPaise }

        val merchants = spends.groupBy { Text.ruleNameKey(it.counterparty) ?: Text.normalizeKey(it.counterparty) }
            .filter { it.key.isNotBlank() }
            .map { (_, list) ->
                val topName = list.groupingBy { it.counterparty }.eachCount().maxByOrNull { it.value }!!.key
                MerchantSlice(topName, list.sumOf { it.amountPaise }, list.size)
            }
            .sortedByDescending { it.amountPaise }
            .take(5)

        val oneTime = visible.filter { it.movement == Movement.ONE_TIME && it.direction == Direction.DEBIT }.sumOf { it.amountPaise }
        val income = visible.filter { it.movement == Movement.INCOME && it.direction == Direction.CREDIT }.sumOf { it.amountPaise }
        val refunds = visible.filter { it.movement == Movement.REFUND }.sumOf { it.amountPaise }
        val investments = visible.filter { it.movement == Movement.INVESTMENT && it.direction == Direction.DEBIT }.sumOf { it.amountPaise }
        val transfers = visible.filter { it.movement == Movement.TRANSFER && it.direction == Direction.DEBIT }.sumOf { it.amountPaise }

        // Fair comparison: while this month is in progress, compare the same number of days of last month.
        val prevMonth = month.minusMonths(1)
        val prevSpend: Long = if (isCurrent) {
            val throughDay = today.dayOfMonth.coerceAtMost(prevMonth.lengthOfMonth())
            txns.filter {
                isSpend(it) && monthOf(it, zone) == prevMonth &&
                    Format.date(it.ts, zone).dayOfMonth <= throughDay
            }.sumOf { it.amountPaise }
        } else {
            txns.filter { isSpend(it) && monthOf(it, zone) == prevMonth }.sumOf { it.amountPaise }
        }
        val delta = if (prevSpend > 0) ((spendPaise - prevSpend).toDouble() / prevSpend * 100.0).toFloat() else null

        val projected: Long? = if (isCurrent && today.dayOfMonth >= 3 && spendPaise > 0) {
            val raw = spendPaise.toDouble() * today.lengthOfMonth() / today.dayOfMonth
            // round to the nearest ₹100 so the number doesn't look falsely precise
            ((raw / 10_000.0).roundToLong() * 10_000L)
        } else null

        return Summary(
            month = month,
            spendPaise = spendPaise,
            oneTimePaise = oneTime,
            incomePaise = income,
            refundPaise = refunds,
            investmentPaise = investments,
            transferPaise = transfers,
            expenseCount = spends.size,
            categories = categories,
            topMerchants = merchants,
            previousSpendPaise = prevSpend,
            deltaPercent = delta,
            projectedPaise = projected,
            isCurrentMonth = isCurrent,
            isPastMonth = isPast,
            daysElapsed = if (isCurrent) today.dayOfMonth else month.lengthOfMonth(),
            daysInMonth = month.lengthOfMonth(),
        )
    }

    fun monthSeries(
        txns: List<Txn>,
        endMonth: YearMonth,
        count: Int = 6,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<MonthPoint> {
        val months = (count - 1 downTo 0).map { endMonth.minusMonths(it.toLong()) }
        val totals = HashMap<YearMonth, Long>()
        txns.filter(::isSpend).forEach { t ->
            val m = monthOf(t, zone)
            if (m in months) totals[m] = (totals[m] ?: 0L) + t.amountPaise
        }
        return months.map { MonthPoint(it, totals[it] ?: 0L) }
    }

    fun budgetStatus(
        budgetPaise: Long,
        spendPaise: Long,
        month: YearMonth,
        today: LocalDate,
    ): BudgetStatus? {
        if (budgetPaise <= 0L || month != YearMonth.from(today)) return null
        val daysLeft = today.lengthOfMonth() - today.dayOfMonth + 1
        val remaining = budgetPaise - spendPaise
        val perDay = if (remaining > 0) remaining / daysLeft else 0L
        return BudgetStatus(
            remainingPaise = remaining,
            perDayPaise = perDay,
            daysLeft = daysLeft,
            fractionUsed = (spendPaise.toFloat() / budgetPaise).coerceIn(0f, 1f),
            overByPaise = if (remaining < 0) -remaining else 0L,
        )
    }
}
