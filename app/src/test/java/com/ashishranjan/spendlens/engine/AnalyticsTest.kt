package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.model.TxnSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class AnalyticsTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 15)

    private var nextId = 1L

    private fun txn(
        at: LocalDateTime,
        amountPaise: Long,
        movement: Movement,
        category: String,
        counterparty: String,
        direction: Direction = if (movement == Movement.INCOME || movement == Movement.REFUND) Direction.CREDIT else Direction.DEBIT,
        source: CategorySource = CategorySource.DICT,
    ): Txn {
        val id = nextId++
        return Txn(
            id = id,
            fingerprint = "test:$id",
            direction = direction,
            amountPaise = amountPaise,
            ts = at.atZone(zone).toInstant().toEpochMilli(),
            counterparty = counterparty,
            source = TxnSource.SMS,
            rawText = "test",
            movement = movement,
            category = category,
            categorySource = source,
            confidence = 1.0,
            needsReview = false,
        )
    }

    private fun sampleTxns(): List<Txn> = listOf(
        // December
        txn(LocalDateTime.of(2026, 12, 1, 9, 0), 5_000_000, Movement.INCOME, Cats.INCOME, "Acme Corp"),
        txn(LocalDateTime.of(2026, 12, 2, 13, 0), 20_000, Movement.EXPENSE, Cats.FOOD, "Swiggy"),
        txn(LocalDateTime.of(2026, 12, 5, 10, 0), 1_000_000, Movement.EXPENSE, Cats.RENT, "Ramesh"),
        txn(LocalDateTime.of(2026, 12, 10, 10, 0), 500_000, Movement.INVESTMENT, Cats.INVESTMENT, "Zerodha"),
        txn(LocalDateTime.of(2026, 12, 11, 10, 0), 300_000, Movement.TRANSFER, Cats.TRANSFER, "Amit"),
        txn(LocalDateTime.of(2026, 12, 12, 21, 0), 30_000, Movement.EXPENSE, Cats.FOOD, "Swiggy"),
        txn(LocalDateTime.of(2026, 12, 14, 10, 0), 2_000_000, Movement.ONE_TIME, Cats.SETUP, "Ikea"),
        txn(LocalDateTime.of(2026, 12, 15, 10, 0), 15_000, Movement.REFUND, Cats.REFUND, "Swiggy"),
        // November
        txn(LocalDateTime.of(2026, 11, 3, 13, 0), 100_000, Movement.EXPENSE, Cats.FOOD, "Swiggy"),
        txn(LocalDateTime.of(2026, 11, 5, 10, 0), 900_000, Movement.EXPENSE, Cats.RENT, "Ramesh"),
        txn(LocalDateTime.of(2026, 11, 20, 13, 0), 99_900, Movement.EXPENSE, Cats.FOOD, "Zomato"),
        // October
        txn(LocalDateTime.of(2026, 10, 4, 10, 0), 900_000, Movement.EXPENSE, Cats.RENT, "Ramesh"),
    )

    @Test
    fun `summary separates spending from transfers investments and one-time costs`() {
        val s = Analytics.summary(sampleTxns(), YearMonth.of(2026, 12), today, zone)

        assertEquals(1_050_000L, s.spendPaise)
        assertEquals(3, s.expenseCount)
        assertEquals(2_000_000L, s.oneTimePaise)
        assertEquals(5_000_000L, s.incomePaise)
        assertEquals(15_000L, s.refundPaise)
        assertEquals(500_000L, s.investmentPaise)
        assertEquals(300_000L, s.transferPaise)
        assertEquals(2, s.categories.size)
        assertEquals(Cats.RENT, s.categories[0].category)
        assertEquals(1_000_000L, s.categories[0].amountPaise)
        assertEquals(Cats.FOOD, s.categories[1].category)
        assertEquals(50_000L, s.categories[1].amountPaise)
        assertEquals(2, s.categories[1].count)
        assertEquals("Ramesh", s.topMerchants[0].name)
        assertEquals(1_000_000L, s.topMerchants[0].amountPaise)
        assertEquals("Swiggy", s.topMerchants[1].name)
        assertEquals(50_000L, s.topMerchants[1].amountPaise)
    }

    @Test
    fun `current month compares same days of previous month and projects month end`() {
        val s = Analytics.summary(sampleTxns(), YearMonth.of(2026, 12), today, zone)

        // Nov 1-15: Zomato Nov 20 is outside the window, so only 100000 + 900000 count.
        assertEquals(1_000_000L, s.previousSpendPaise)
        assertEquals(5f, s.deltaPercent!!, 0.001f)
        // 1050000 * 31 / 15 = 2170000 paise
        assertEquals(2_170_000L, s.projectedPaise)
        assertEquals(true, s.isCurrentMonth)
        assertEquals(15, s.daysElapsed)
        assertEquals(31, s.daysInMonth)
    }

    @Test
    fun `past month compares against full previous month`() {
        val s = Analytics.summary(sampleTxns(), YearMonth.of(2026, 11), today, zone)
        assertEquals(1_099_900L, s.spendPaise)
        assertEquals(900_000L, s.previousSpendPaise) // October full
        assertEquals(22.211f, s.deltaPercent!!, 0.01f)
        assertNull(s.projectedPaise)
        assertEquals(true, s.isPastMonth)
        assertEquals(199_900L, s.categories.first { it.category == Cats.FOOD }.amountPaise)
    }

    @Test
    fun `empty future or month without data stays zero`() {
        val s = Analytics.summary(sampleTxns(), YearMonth.of(2026, 9), today, zone)
        assertEquals(0L, s.spendPaise)
        assertEquals(0L, s.previousSpendPaise)
        assertNull(s.deltaPercent)
        assertEquals(0, s.categories.size)
        assertEquals(0, s.topMerchants.size)
    }

    @Test
    fun `six month series has six points ending at requested month`() {
        val series = Analytics.monthSeries(sampleTxns(), YearMonth.of(2026, 12), 6, zone)
        assertEquals(6, series.size)
        assertEquals(YearMonth.of(2026, 7), series.first().month)
        assertEquals(YearMonth.of(2026, 12), series.last().month)
        assertEquals(0L, series[0].spendPaise)
        assertEquals(900_000L, series.first { it.month == YearMonth.of(2026, 10) }.spendPaise)
        assertEquals(1_099_900L, series.first { it.month == YearMonth.of(2026, 11) }.spendPaise)
        assertEquals(1_050_000L, series.first { it.month == YearMonth.of(2026, 12) }.spendPaise)
    }

    @Test
    fun `budget status computes per day safe spend and overage`() {
        val ok = Analytics.budgetStatus(
            budgetPaise = 1_500_000,
            spendPaise = 1_050_000,
            month = YearMonth.of(2026, 12),
            today = today,
        )
        assertNotNull(ok)
        assertEquals(450_000L, ok!!.remainingPaise)
        assertEquals(450_000L / 17, ok.perDayPaise)
        assertEquals(17, ok.daysLeft)
        assertEquals(0.7f, ok.fractionUsed, 0.0001f)
        assertEquals(0L, ok.overByPaise)

        val over = Analytics.budgetStatus(1_000_000, 1_050_000, YearMonth.of(2026, 12), today)!!
        assertEquals(-50_000L, over.remainingPaise)
        assertEquals(0L, over.perDayPaise)
        assertEquals(50_000L, over.overByPaise)
        assertEquals(1f, over.fractionUsed, 0.0001f)

        // no budget, or looking at another month -> null
        assertNull(Analytics.budgetStatus(0, 1_000_000, YearMonth.of(2026, 12), today))
        assertNull(Analytics.budgetStatus(1_500_000, 1_050_000, YearMonth.of(2026, 11), today))
    }

    @Test
    fun `formatting uses indian grouping and compact units`() {
        assertEquals("1,23,456", Format.groupIndian(123_456))
        assertEquals("12,345", Format.groupIndian(12_345))
        assertEquals("999", Format.groupIndian(999))
        assertEquals("-1,234", Format.groupIndian(-1_234))
        assertEquals("₹250", Format.inr(25_000))
        assertEquals("₹1,23,457", Format.inr(12_345_678))
        assertEquals("₹12,345.50", Format.inr(1_234_550, showPaise = true))
        assertEquals("₹12.3k", Format.compactInr(1_234_500))
        assertEquals("₹1L", Format.compactInr(10_000_000))
        assertEquals("₹1.2Cr", Format.compactInr(1_200_000_000))
        assertEquals("₹500", Format.compactInr(50_000))
    }
}
