package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.TxnSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SmsParserTest {

    private val ts = 1_800_000_000_000L // fixed timestamp; parser doesn't care about the date

    @Test
    fun `parses hdfc vpa debit`() {
        val p = SmsParser.parse(
            "Rs.250.00 debited from A/c XX1234 on 27-12-26 to VPA swiggy@icici (UPI Ref 123456789012) - HDFC Bank",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("swiggy@icici", p.vpa)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("123456789012", p.refId)
        assertEquals("HDFC Bank", p.via)
        assertEquals(TxnSource.SMS, p.source)
    }

    @Test
    fun `parses sbi debit without rupee symbol`() {
        val p = SmsParser.parse(
            "Dear UPI user A/C X1234 debited by 250.0 on date 27Dec26 trf to SWIGGY Refno 123456789. If not done by u, fwd this SMS to 9223008000",
            "VK-SBIINB", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("123456789", p.refId)
        assertEquals("SBI", p.via)
    }

    @Test
    fun `parses icici debit with full debit word`() {
        val p = SmsParser.parse(
            "Dear Customer, Acct XX123 Debit Rs.250.00 on 27-Dec-26 to VPA swiggy@icici (UPI Ref 123456). Available Balance Rs.5000.00",
            "AD-ICICIB", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("swiggy@icici", p.vpa)
        assertEquals("ICICI Bank", p.via)
    }

    @Test
    fun `parses axis debit where merchant is vpa`() {
        val p = SmsParser.parse(
            "Rs.250.00 debited from A/c no. XX1234 on 27-12-26 to swiggy@icici. UPI Ref 123456789. Avl Bal Rs.5000.00",
            "AD-AXISBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("Swiggy", p.counterparty)
        assertEquals("swiggy@icici", p.vpa)
        assertEquals("Axis Bank", p.via)
    }

    @Test
    fun `parses credit with payer name`() {
        val p = SmsParser.parse(
            "Dear Customer, Acct XX123 has been credited with INR 500.00 on 27-Dec-26 by UPI from RAHUL SHARMA (UPI Ref 555555555).",
            "AD-ICICIB", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(50000L, p.amountPaise)
        assertEquals("Rahul Sharma", p.counterparty)
        assertEquals("555555555", p.refId)
    }

    @Test
    fun `parses sbi credit from person`() {
        val p = SmsParser.parse(
            "Dear UPI user A/C X1234 credited by 500.0 on date 27Dec26 from RAHUL Refno 123456789",
            "VK-SBIINB", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(50000L, p.amountPaise)
        assertEquals("Rahul", p.counterparty)
    }

    @Test
    fun `phone number vpa becomes generic UPI user`() {
        val p = SmsParser.parse(
            "Rs 1,200.00 credited to A/c XX1234 on 27-12-26 from 9876543210@ybl. UPI Ref 777777777",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(120000L, p.amountPaise)
        assertEquals("9876543210@ybl", p.vpa)
        assertEquals("UPI User", p.counterparty)
    }

    @Test
    fun `parses credit card spend`() {
        val p = SmsParser.parse(
            "Spent Rs.250 on your HDFC Bank Credit Card ending 1234 at SWIGGY on 27-12-26.",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals(25000L, p.amountPaise)
        assertEquals("Swiggy", p.counterparty)
    }

    @Test
    fun `credit card wording alone does not mean a credit`() {
        val p = SmsParser.parse(
            "Rs.500 spent on HDFC Bank Credit Card at ZOMATO on 27-12-26",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals("Zomato", p.counterparty)
    }

    @Test
    fun `parses neft credit from company`() {
        val p = SmsParser.parse(
            "NEFT Rs.5,000.00 credited to A/c XX1234 from ACME SOLUTIONS PVT LTD on 27-12-26",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.CREDIT, p!!.direction)
        assertEquals(500000L, p.amountPaise)
        assertEquals("Acme Solutions Pvt Ltd", p.counterparty)
    }

    @Test
    fun `parses inr amount with commas`() {
        val p = SmsParser.parse(
            "Rs 1,23,456.78 debited from A/c XX1234 to VPA nobroker@icici on 27-12-26 UPI Ref 123456789",
            "AD-HDFCBK", ts,
        )
        assertNotNull(p)
        assertEquals(12345678L, p!!.amountPaise)
        assertEquals("Nobroker", p.counterparty)
    }

    @Test
    fun `rejects otp messages`() {
        val p = SmsParser.parse(
            "123456 is your OTP for payment of Rs.500 to Swiggy. Do not share it with anyone.",
            "AD-HDFCBK", ts,
        )
        assertNull(p)
    }

    @Test
    fun `rejects future debits`() {
        val p = SmsParser.parse(
            "Rs.500 will be debited from A/c XX1234 on 28-12-26 for Netflix subscription",
            "AD-HDFCBK", ts,
        )
        assertNull(p)
    }

    @Test
    fun `rejects promos`() {
        assertNull(
            SmsParser.parse(
                "Get Rs.500 cashback on your HDFC Bank Credit Card. Apply now!",
                "AD-HDFCBK", ts,
            )
        )
        assertNull(
            SmsParser.parse(
                "Your HDFC Bank Credit Card statement is ready. Total due Rs.5,000.",
                "AD-HDFCBK", ts,
            )
        )
        assertNull(
            SmsParser.parse(
                "Your credit limit is now Rs.50,000 on your HDFC Bank Credit Card",
                "AD-HDFCBK", ts,
            )
        )
    }

    @Test
    fun `rejects failed payments`() {
        val p = SmsParser.parse(
            "Rs.500 debited from A/c XX1234 to Swiggy failed. Amount will be refunded.",
            "AD-HDFCBK", ts,
        )
        assertNull(p)
    }

    @Test
    fun `rejects payment requests`() {
        val p = SmsParser.parse(
            "Rahul has requested Rs 500 from you on UPI. Approve to pay.",
            "AD-HDFCBK", ts,
        )
        assertNull(p)
    }

    @Test
    fun `rejects messages from personal mobile numbers`() {
        val p = SmsParser.parse(
            "Paid Rs 500 to Ramesh via UPI just now",
            "9876543210", ts,
        )
        assertNull(p)
    }

    @Test
    fun `rejects random non transaction texts`() {
        assertNull(SmsParser.parse("Your account balance is Rs 5000 as of today. Have a nice day!", "AD-HDFCBK", ts))
        assertNull(SmsParser.parse("Please find the details of your Rs 500 payment below", null, ts))
        assertNull(SmsParser.parse("Get 500 reward points on every Rs 500 spent on your HDFC Bank Credit Card", "AD-HDFCBK", ts))
    }

    @Test
    fun `marked as debit when merchant also says credited to`() {
        // SBI-style wording where money is debited from the customer and sent onward.
        val p = SmsParser.parse(
            "Dear UPI user A/C X1234 debited by 1200.0 on date 27Dec26 trf to VPA zerodha@icici Refno 9988776655",
            "VK-SBIINB", ts,
        )
        assertNotNull(p)
        assertEquals(Direction.DEBIT, p!!.direction)
        assertEquals("Zerodha", p.counterparty)
        assertEquals("zerodha@icici", p.vpa)
    }
}
