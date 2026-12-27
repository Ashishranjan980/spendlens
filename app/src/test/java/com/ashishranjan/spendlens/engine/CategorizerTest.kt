package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Classification
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CategorizerTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    private fun ts(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun debit(
        counterparty: String,
        amountPaise: Long,
        ts: Long,
        vpa: String? = null,
        raw: String = "Rs. ${amountPaise / 100} debited to $counterparty",
    ) = Categorizer.TxnDraft(Direction.DEBIT, amountPaise, ts, counterparty, vpa, raw)

    private fun credit(
        counterparty: String,
        amountPaise: Long,
        ts: Long,
        raw: String,
    ) = Categorizer.TxnDraft(Direction.CREDIT, amountPaise, ts, counterparty, null, raw)

    private fun classify(d: Categorizer.TxnDraft, rules: List<Rule> = emptyList()): Classification =
        Categorizer.categorize(d, rules, zone)

    @Test
    fun `dictionary maps swiggy from vpa handle`() {
        val c = classify(debit("Swiggy", 25000, ts(2026, 12, 27, 13), vpa = "swiggy@icici"))
        assertEquals(Movement.EXPENSE, c.movement)
        assertEquals(Cats.FOOD, c.category)
        assertEquals(CategorySource.DICT, c.categorySource)
        assertFalse(c.needsReview)
    }

    @Test
    fun `instamart is groceries even though swiggy is food`() {
        val c = classify(debit("Swiggy Instamart", 45000, ts(2026, 12, 27, 13)))
        assertEquals(Cats.GROCERIES, c.category)
        assertEquals(CategorySource.DICT, c.categorySource)
    }

    @Test
    fun `zerodha is an investment not spending`() {
        val c = classify(debit("Zerodha", 500000, ts(2026, 12, 27, 10)))
        assertEquals(Movement.INVESTMENT, c.movement)
        assertEquals(Cats.INVESTMENT, c.category)
        assertFalse(c.needsReview)
    }

    @Test
    fun `cred card bill is a transfer`() {
        val c = classify(debit("CRED", 1200000, ts(2026, 12, 27, 10)))
        assertEquals(Movement.TRANSFER, c.movement)
        assertEquals(Cats.TRANSFER, c.category)
    }

    @Test
    fun `concatenated vpa local part matches dictionary keyword`() {
        val c = classify(debit("Krishnatiffin", 8000, ts(2026, 12, 27, 9), vpa = "krishnatiffin@ybl"))
        assertEquals(Cats.FOOD, c.category)
        assertEquals(CategorySource.DICT, c.categorySource)
    }

    @Test
    fun `raw text fallback finds merchant when counterparty is generic`() {
        val hit = MerchantDictionary.lookup("Unknown", null, "Rs. 250 debited from A/c XX1234 to VPA swiggy@icici")
        assertEquals(Cats.FOOD, hit?.category)
        val noise = MerchantDictionary.lookup("Rahul", null, "You paid ₹250 to Rahul using Google Pay")
        assertEquals(null, noise)
    }

    @Test
    fun `bank words do not trigger dictionary hits`() {
        val hit = MerchantDictionary.lookup("Rahul", null, "Rs. 500 debited from HDFC Bank A/c XX1234, UPI Ref 123456")
        assertEquals(null, hit)
    }

    @Test
    fun `lunch time breakfast and dinner guesses require review`() {
        val lunch = classify(debit("Rahul", 25000, ts(2026, 12, 27, 13)))
        assertEquals(Cats.FOOD, lunch.category)
        assertEquals(CategorySource.BEHAVIOR, lunch.categorySource)
        assertTrue(lunch.needsReview)

        val breakfast = classify(debit("Rahul", 6000, ts(2026, 12, 27, 8, 30)))
        assertEquals(Cats.FOOD, breakfast.category)
        assertTrue(breakfast.needsReview)

        val dinner = classify(debit("Rahul", 45000, ts(2026, 12, 27, 21)))
        assertEquals(Cats.FOOD, dinner.category)
        assertTrue(dinner.needsReview)
    }

    @Test
    fun `large debit early in the month to a person is guessed as rent`() {
        val c = classify(debit("Ramesh", 1_200_000, ts(2026, 12, 3, 13)))
        assertEquals(Cats.RENT, c.category)
        assertEquals(CategorySource.BEHAVIOR, c.categorySource)
        assertTrue(c.needsReview)
    }

    @Test
    fun `large debit late in the month is not guessed as rent`() {
        val c = classify(debit("Rahul", 900_000, ts(2026, 12, 20, 13)))
        assertEquals(Cats.OTHER, c.category)
        assertEquals(CategorySource.NONE, c.categorySource)
        assertTrue(c.needsReview)
    }

    @Test
    fun `saved rule beats dictionary and behaviour`() {
        val rules = listOf(
            Rule(id = 1, nameKey = "rahul", vpa = null, movement = Movement.EXPENSE, category = Cats.FAMILY, label = "Rahul")
        )
        val c = classify(debit("Rahul", 25000, ts(2026, 12, 27, 13)), rules)
        assertEquals(Cats.FAMILY, c.category)
        assertEquals(CategorySource.RULE, c.categorySource)
        assertFalse(c.needsReview)
    }

    @Test
    fun `rule can mark a counterparty as transfer`() {
        val rules = listOf(
            Rule(id = 1, nameKey = "swiggy", vpa = null, movement = Movement.TRANSFER, category = Cats.TRANSFER, label = "Swiggy")
        )
        val c = classify(debit("Swiggy", 25000, ts(2026, 12, 27, 13)), rules)
        assertEquals(Movement.TRANSFER, c.movement)
        assertEquals(Cats.TRANSFER, c.category)
    }

    @Test
    fun `vpa rule matches when name differs`() {
        val rules = listOf(
            Rule(id = 1, nameKey = null, vpa = "paytmqr123@paytm", movement = Movement.EXPENSE, category = Cats.GROCERIES, label = "Corner shop")
        )
        val c = classify(debit("QR Merchant", 12000, ts(2026, 12, 27, 13), vpa = "paytmqr123@paytm"), rules)
        assertEquals(Cats.GROCERIES, c.category)
        assertEquals(CategorySource.RULE, c.categorySource)
    }

    @Test
    fun `credits - salary refund company and person`() {
        val salary = classify(credit("Acme Corp", 5000000, ts(2026, 12, 1, 10), "salary credited to A/c XX1234"))
        assertEquals(Movement.INCOME, salary.movement)
        assertEquals(CategorySource.DICT, salary.categorySource)
        assertFalse(salary.needsReview)

        val refund = classify(credit("Swiggy", 15000, ts(2026, 12, 2, 10), "Rs 150 refund credited to A/c XX1234 from Swiggy"))
        assertEquals(Movement.REFUND, refund.movement)
        assertFalse(refund.needsReview)

        val company = classify(credit("Acme Solutions Pvt Ltd", 500000, ts(2026, 12, 2, 10), "Rs 5000 credited to A/c XX1234 from Acme Solutions Pvt Ltd"))
        assertEquals(Movement.INCOME, company.movement)
        assertTrue(company.needsReview)

        val friend = classify(credit("Rahul", 50000, ts(2026, 12, 2, 10), "Rs 500 credited to A/c XX1234 from Rahul"))
        assertEquals(Movement.TRANSFER, friend.movement)
        assertTrue(friend.needsReview)
    }

    @Test
    fun `alternatives differ for qr merchants and people`() {
        val qr = Categorizer.alternatives(Direction.DEBIT, 12000, Movement.EXPENSE, Cats.OTHER, "QR Merchant")
        assertTrue(qr.any { it.category == Cats.GROCERIES })
        val person = Categorizer.alternatives(Direction.DEBIT, 12000, Movement.EXPENSE, Cats.FOOD, "Rahul")
        assertTrue(person.any { it.movement == Movement.TRANSFER })
        assertTrue(person.none { it.category == Cats.FOOD })
        val credit = Categorizer.alternatives(Direction.CREDIT, 50000, Movement.TRANSFER, Cats.TRANSFER, "Rahul")
        assertTrue(credit.any { it.movement == Movement.INCOME })
    }
}
