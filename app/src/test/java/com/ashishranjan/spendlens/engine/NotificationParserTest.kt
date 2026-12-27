package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.TxnSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationParserTest {

    private val ts = 1_800_000_000_000L

    @Test
    fun `parses gpay paid notification`() {
        val p = NotificationParser.parse(
            "com.google.android.apps.nbu.paisa.user",
            "Payment Successful",
            "You paid ₹250 to Swiggy",
            ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("Google Pay", p.via)
        assertEquals(TxnSource.NOTIF, p.source)
    }

    @Test
    fun `parses phonepe successful payment`() {
        val p = NotificationParser.parse(
            "com.phonepe.app",
            "Payment Successful",
            "Payment of ₹250 to Swiggy is successful.",
            ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("PhonePe", p.via)
    }

    @Test
    fun `parses paytm paid notification`() {
        val p = NotificationParser.parse("net.one97.paytm", "", "₹1,250.50 paid to Krishna Tiffin Center", ts)
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(125050L, p.amountPaise)
        assertEquals("Krishna Tiffin Center", p.counterparty)
    }

    @Test
    fun `parses received from person`() {
        val p = NotificationParser.parse(
            "com.google.android.apps.nbu.paisa.user",
            "Payment received",
            "You received ₹500 from Rahul",
            ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(50000L, p.amountPaise)
        assertEquals("Rahul", p.counterparty)
    }

    @Test
    fun `payment received from wording is a credit`() {
        val p = NotificationParser.parse(
            "com.phonepe.app",
            "Payment received",
            "Payment received: ₹500 from Rahul",
            ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals("Rahul", p.counterparty)
    }

    @Test
    fun `money received with colon`() {
        val p = NotificationParser.parse("com.phonepe.app", "", "Money received: ₹500 from Rahul", ts)
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals("Rahul", p.counterparty)
    }

    @Test
    fun `cashback received is parsed as credit`() {
        val p = NotificationParser.parse("com.phonepe.app", "", "You received a cashback of ₹50", ts)
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(5000L, p.amountPaise)
    }

    @Test
    fun `rejects payment requests`() {
        assertNull(
            NotificationParser.parse("com.phonepe.app", "Payment request", "Rahul has requested ₹500. Tap to pay", ts)
        )
    }

    @Test
    fun `rejects failed and pending payments`() {
        assertNull(
            NotificationParser.parse("com.phonepe.app", "Payment failed", "Payment of ₹250 to Swiggy failed", ts)
        )
        assertNull(
            NotificationParser.parse("com.phonepe.app", "Payment pending", "Payment to Swiggy is pending", ts)
        )
    }

    @Test
    fun `rejects promos`() {
        assertNull(
            NotificationParser.parse("net.one97.paytm", "Offer", "Get cashback up to ₹100 on your next payment", ts)
        )
    }

    @Test
    fun `rejects unknown packages`() {
        assertNull(
            NotificationParser.parse("com.example.chat", "Rahul", "You paid ₹250 to Swiggy", ts)
        )
    }

    @Test
    fun `rejects text without both direction and amount`() {
        assertNull(NotificationParser.parse("com.phonepe.app", "PhonePe", "Payment successful", ts))
        assertNull(NotificationParser.parse("com.phonepe.app", "PhonePe", "₹250", ts))
    }
}
