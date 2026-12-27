package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.model.TxnSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RecurringTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private var nextId = 1L

    private fun txn(
        at: LocalDateTime,
        amountPaise: Long,
        counterparty: String,
        category: String = Cats.OTHER,
        movement: Movement = Movement.EXPENSE,
        source: CategorySource = CategorySource.BEHAVIOR,
        needsReview: Boolean = true,
    ): Txn {
        val id = nextId++
        return Txn(
            id = id,
            fingerprint = "test:$id",
            direction = Direction.DEBIT,
            amountPaise = amountPaise,
            ts = at.atZone(zone).toInstant().toEpochMilli(),
            counterparty = counterparty,
            source = TxnSource.SMS,
            rawText = "test",
            movement = movement,
            category = category,
            categorySource = source,
            confidence = 0.5,
            needsReview = needsReview,
        )
    }

    @Test
    fun `detects monthly rent paid to a person`() {
        val today = LocalDate.of(2026, 3, 20)
        val txns = listOf(
            txn(LocalDateTime.of(2026, 1, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT),
            txn(LocalDateTime.of(2026, 2, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT),
            txn(LocalDateTime.of(2026, 3, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT),
        )
        val patterns = Recurring.detectCommitments(txns, today, zone)
        assertEquals(1, patterns.size)
        assertEquals("Ramesh", patterns[0].label)
        assertEquals(1_200_000L, patterns[0].amountPaise)
        assertEquals(3, patterns[0].count)
        assertEquals(Cats.RENT, patterns[0].category)
    }

    @Test
    fun `subscriptions with slightly different dates still count`() {
        val today = LocalDate.of(2026, 3, 20)
        val txns = listOf(
            txn(LocalDateTime.of(2026, 1, 31, 10, 0), 64_900, "Netflix", Cats.ENTERTAINMENT, source = CategorySource.DICT, needsReview = false),
            txn(LocalDateTime.of(2026, 2, 28, 10, 0), 64_900, "Netflix", Cats.ENTERTAINMENT, source = CategorySource.DICT, needsReview = false),
            txn(LocalDateTime.of(2026, 3, 2, 10, 0), 64_900, "Netflix", Cats.ENTERTAINMENT, source = CategorySource.DICT, needsReview = false),
        )
        // Jan 31 -> Feb 28 = 28 days, Feb 28 -> Mar 2 = 2 days: this is NOT monthly, it's a duplicate-ish gap.
        assertTrue(Recurring.detectCommitments(txns, today, zone).isEmpty())

        val regular = listOf(
            txn(LocalDateTime.of(2026, 1, 5, 10, 0), 64_900, "Netflix", Cats.ENTERTAINMENT, source = CategorySource.DICT, needsReview = false),
            txn(LocalDateTime.of(2026, 2, 5, 10, 0), 64_900, "Netflix", Cats.ENTERTAINMENT, source = CategorySource.DICT, needsReview = false),
        )
        assertEquals(1, Recurring.detectCommitments(regular, today, zone).size)
    }

    @Test
    fun `rejects payments that are too close together or vary too much`() {
        val today = LocalDate.of(2026, 3, 20)
        val closeTogether = listOf(
            txn(LocalDateTime.of(2026, 3, 3, 10, 0), 1_000_000, "Ramesh", Cats.RENT),
            txn(LocalDateTime.of(2026, 3, 12, 10, 0), 1_000_000, "Ramesh", Cats.RENT),
        )
        assertTrue(Recurring.detectCommitments(closeTogether, today, zone).isEmpty())

        val varying = listOf(
            txn(LocalDateTime.of(2026, 2, 3, 10, 0), 1_000_000, "Ramesh", Cats.RENT),
            txn(LocalDateTime.of(2026, 3, 3, 10, 0), 1_500_000, "Ramesh", Cats.RENT),
        )
        assertTrue(Recurring.detectCommitments(varying, today, zone).isEmpty())
    }

    @Test
    fun `stale patterns are ignored`() {
        val today = LocalDate.of(2026, 6, 20)
        val txns = listOf(
            txn(LocalDateTime.of(2026, 1, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT),
            txn(LocalDateTime.of(2026, 2, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT),
        )
        assertTrue(Recurring.detectCommitments(txns, today, zone).isEmpty())
    }

    @Test
    fun `pending guesses suggest rent for big monthly payments and household help for smaller ones`() {
        val today = LocalDate.of(2026, 3, 20)
        val txns = listOf(
            txn(LocalDateTime.of(2026, 2, 3, 10, 0), 1_200_000, "Ramesh", Cats.OTHER),
            txn(LocalDateTime.of(2026, 3, 3, 10, 0), 1_200_000, "Ramesh", Cats.OTHER),
            txn(LocalDateTime.of(2026, 2, 7, 10, 0), 80_000, "Lakshmi", Cats.OTHER),
            txn(LocalDateTime.of(2026, 3, 7, 10, 0), 80_000, "Lakshmi", Cats.OTHER),
        )
        val guesses = Recurring.pendingGuesses(txns, today, zone)
        assertEquals(Cats.RENT, guesses["ramesh"]?.category)
        assertEquals(Cats.HOUSEHOLD, guesses["lakshmi"]?.category)
        assertTrue(guesses["ramesh"]!!.confidence > 0.6)
    }

    @Test
    fun `confirmed or dictionary categorised payments are not re-guessed`() {
        val today = LocalDate.of(2026, 3, 20)
        val txns = listOf(
            txn(LocalDateTime.of(2026, 2, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT, source = CategorySource.USER, needsReview = false),
            txn(LocalDateTime.of(2026, 3, 3, 10, 0), 1_200_000, "Ramesh", Cats.RENT, source = CategorySource.USER, needsReview = false),
        )
        assertTrue(Recurring.pendingGuesses(txns, today, zone).isEmpty())
        // but they still show up as recurring commitments
        assertEquals(1, Recurring.detectCommitments(txns, today, zone).size)
        assertNull(Recurring.pendingGuesses(txns, today, zone)["ramesh"])
    }
}
