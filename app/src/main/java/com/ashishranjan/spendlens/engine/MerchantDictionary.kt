package com.ashishranjan.spendlens.engine

import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Movement

/**
 * Brand / merchant keyword dictionary tuned for Indian (especially Bangalore) UPI life.
 * Matching is token based so "cred" never matches "credited" and "jio" never matches "jiohotstar".
 */
object MerchantDictionary {

    data class Hit(val movement: Movement, val category: String, val confidence: Double = 0.95)

    private data class Entry(val keywords: List<String>, val hit: Hit)

    private fun spend(keywords: String, category: String) =
        Entry(keywords.split(",").map { it.trim() }, Hit(Movement.EXPENSE, category))

    private fun invest(keywords: String) =
        Entry(keywords.split(",").map { it.trim() }, Hit(Movement.INVESTMENT, Cats.INVESTMENT))

    private fun transfer(keywords: String) =
        Entry(keywords.split(",").map { it.trim() }, Hit(Movement.TRANSFER, Cats.TRANSFER))

    /**
     * Order matters: entries listed earlier win when several keywords match,
     * e.g. "swiggy instamart" must hit Groceries before "swiggy" hits Food.
     */
    private val ENTRIES: List<Entry> = listOf(
        // ---- highly specific combos first ----
        spend("instamart, swiggy instamart, swiggyinstamart", Cats.GROCERIES),
        spend("amazon fresh, amazon now, amazonfresh", Cats.GROCERIES),
        spend("amazon prime, amzn prime, prime video, primevideo, amazon prime video", Cats.ENTERTAINMENT),
        spend("jio cinema, jiocinema, jiohotstar, jio hotstar, hotstar", Cats.ENTERTAINMENT),
        spend("apple music, apple tv, apple one, icloud", Cats.ENTERTAINMENT),
        spend("google one, google play, google storage, youtube premium, youtube music, youtube", Cats.ENTERTAINMENT),
        spend("tata play, tata sky, tatasky, d2h, dish tv, sun direct", Cats.BILLS),
        spend("act fibernet, actfibernet, airtel xstream, xstream, hathway", Cats.BILLS),
        spend("apollo pharmacy, apollo 24 7, apollo247, apollo 24x7", Cats.HEALTH),
        spend("hdfc life, hdfc ergo, hdfc insurance", Cats.INSURANCE),
        spend("icici prudential, icici lombard, icici insurance", Cats.INSURANCE),
        spend("star health, niva bupa, care health", Cats.INSURANCE),
        spend("bajaj allianz, tata aig, new india assurance", Cats.INSURANCE),
        spend("policybazaar, policy bazaar, acko, go digit, godigit, insurance, lic", Cats.INSURANCE),
        spend("urban company, urbancompany, urbanclap, urban clap", Cats.HOUSEHOLD),

        // ---- investments & transfers (not spending) ----
        invest("zerodha, groww, upstox, angel one, angelone, 5paisa, icici direct, hdfc securities, kotak securities, paytm money, dhan, indmoney, ind money, smallcase, mutual fund, mutual funds, mf purchase, sip, nps, ppf, fixed deposit, recurring deposit, gold bond, sgb"),
        transfer("cred, credit card, credit card bill, cc bill, card bill payment"),

        // ---- rent ----
        spend("rent, house rent, room rent, pg, hostel, nobroker, no broker, stanza living, stanza, zolo, colive, nestaway, landlord", Cats.RENT),

        // ---- food & dining ----
        spend("swiggy, swiggy foods, zomato, zomato gold, dominos, dominos pizza, pizza hut, pizzahut, kfc, burger king, burgerking, mcdonalds, mcdonald, dunkin, dunkin donuts, starbucks, ccd, cafe coffee day, chaayos, chai point, chaipoint, third wave coffee, third wave, thirdwave, blue tokai, bluetokai, a2b, adyar ananda bhavan, sagar ratna, ctr, mtr, truffles, meghana, meghana foods, paradise, bawarchi, behrouz, behrouz biryani, faasos, eatfit, eatsure, eat sure, box8, haldiram, haldirams, wow momo, womomo, keventers, baskin robbins, baskin, biryani, biryani blues, empire, rameshwaram cafe, brahmins coffee bar, toit, windmills craftworks, restaurant, restaurants, cafe, cafes, coffee, bakery, bakers, bakehouse, biriyani, tiffin, tiffins, darshini, canteen, mess, caterers, sweets, sweet shop, juice, juices, ice cream, icecream, momo, momos, pizza, pizzas, burger, burgers, shawarma, rolls, kebab, dosa, idli, chaat, pani puri, food, foods, eatery, kitchen, grill, barbeque, bbq, brewery, brewpub, pub, bistro, creamery, paratha, parathas, chinese, udupi, bhavan", Cats.FOOD),
        spend("chai, tea, tea shop, tea stall, cutting chai", Cats.FOOD),

        // ---- groceries & quick commerce ----
        spend("bigbasket, big basket, bbnow, bb now, bb daily, bbdaily, blinkit, zepto, zepto cafe, dmart, d mart, dmart ready, reliance fresh, reliance smart, jiomart, jio mart, more supermarket, spencers, spencer s, ratnadeep, star bazaar, star market, nilgiris, heritage fresh, freshmart, fresh mart, kirana, kiranas, supermarket, super market, supermart, provision, provisions, provision store, general store, grocery, groceries, vegetables, vegetable, fruits, fruit, milk, dairy, nandini, aavin, country delight, countrydelight, licious, fresh to home, freshtohome, zorko, milkbasket, milk basket, gourmet, natures basket, nature s basket", Cats.GROCERIES),

        // ---- transport ----
        spend("fastag, uber, uber india, ola, ola electric, olamoney, rapido, namma yatri, nammayatri, blusmart, blu smart, bounce, yulu, metro, namma metro, bmrcl, bmtc, vayu vajra, ksrtc, indrive, in drive, auto, auto rickshaw, rickshaw, cab, taxi, parking, park+, park plus, toll, petrol, diesel, fuel, indian oil, iocl, bpcl, hpcl, hp petrol, hindustan petroleum, bharat petroleum, nayara, shell, tyre, tyres, puncture, car wash, car service, service station, charging, ev charging", Cats.TRANSPORT),

        // ---- bills & utilities ----
        spend("bescom, bwssb, bangalore electricity, bangalore water, electricity, electric bill, power bill, water bill, gas bill, gas, indane, bharat gas, hp gas, lpg, jio, jio fiber, jiofiber, airtel, airtel fiber, broadband, wifi, vodafone, vi recharge, bsnl, maintenance, society maintenance, apartment maintenance, society, apartment, association, mygate, recharge, mobile recharge, dth recharge, water can, watercan, bisleri, water supplier", Cats.BILLS),

        // ---- shopping ----
        spend("amazon, amazon india, amazon in, flipkart, myntra, ajio, meesho, tatacliq, tata cliq, nykaa, nykaa fashion, nykaa man, tanishq, caratlane, carat lane, bluestone, blue stone, lenskart, decathlon, ikea, croma, reliance digital, vijay sales, zudio, westside, pantaloons, lifestyle, max fashion, shoppers stop, bata, puma, adidas, nike, uniqlo, zara, levis, levi s, snitch, bewakoof, souled store, the souled store, boat, noise, fire boltt, fireboltt, firstcry, first cry, hopscotch, pepperfry, urban ladder, wakefit, sleepwell, kurlon, godrej interio, nilkamal, furniture, furnishing, furnishings, electronics, apple, apple store, oneplus, samsung, realme, oppo, vivo, reliance trends, trends, titan, mall", Cats.SHOPPING),

        // ---- entertainment & subscriptions ----
        spend("netflix, sonyliv, sony liv, zee5, zee 5, sun nxt, sunnxt, aha, voot, mxplayer, mx player, spotify, gaana, wynk, jiosaavn, jio saavn, audible, bookmyshow, book my show, pvr, pvr cinemas, inox, cinepolis, cinepolise, movie, movies, cinema, multiplex, steam, playstation, xbox, discord nitro, chatgpt, openai, claude, anthropic, canva, notion, microsoft 365, adobe, subscription, subscriptions, prime membership", Cats.ENTERTAINMENT),

        // ---- health & fitness ----
        spend("apollo, pharmeasy, netmeds, tata 1mg, 1mg, medplus, wellness forever, truemeds, practo, cult, cultfit, cult fit, curefit, cure fit, gym, gyms, fitness, yoga, physio, physiotherapy, dental, dentist, clinic, hospital, diagnostics, diagnostic, thyrocare, dr lal, lal pathlabs, pathlabs, redcliffe, healthify, healthkart, pharmacy, medical, medicals, medical store, doctor, medicines, medicine, lab test, body checkup, health checkup", Cats.HEALTH),

        // ---- personal care ----
        spend("salon, salons, barber, haircut, hair cut, spa, massage, parlour, parlor, beauty, beauty parlour, lakme, lakme salon, enrich, green trends, jawed habib, toni guy, toni and guy, bodycraft, nail, nails, waxing, facial, threading, grooming, cosmetics", Cats.PERSONAL_CARE),

        // ---- household help ----
        spend("maid, housekeeping, house keeping, cook, bai, helping hands, plumber, plumbing, electrician, carpenter, cleaning, deep cleaning, pest control, laundry, dhobi, dry clean, dryclean, ironing, domestic help, sweeper, house help, home help, cook services", Cats.HOUSEHOLD),

        // ---- travel ----
        spend("makemytrip, make my trip, goibibo, cleartrip, yatra, irctc, ixigo, easemytrip, easy my trip, redbus, red bus, flight, flights, airline, airlines, indigo, indigo airlines, air india, airindia, akasa, akasa air, spicejet, vistara, airbnb, oyo, treebo, fabhotels, agoda, booking com, resort, resorts, homestay, visa, passport, travel, trip, honeymoon, tour package, holiday package", Cats.TRAVEL),

        // ---- education ----
        spend("udemy, coursera, byjus, byju, byju s, unacademy, physicswallah, physics wallah, vedantu, toppr, testbook, college, school, university, tuition, exam, exam fee, books, book, stationery, course, courses, classes, coaching, library", Cats.EDUCATION),

        // ---- fees & charges ----
        spend("late fee, annual fee, processing fee, convenience fee, platform fee, transaction fee, bank charges, sms charges, service charges, penalty, challan, gst, gst payment, tds, minimum balance charges, bounce charges, atm charges, platform fees, convenience fees, booking fee, ticket fee, brokerage", Cats.FEES),

        // ---- family & friends (generic markers, rarely matched on brands) ----
        spend("gift, gifts", Cats.FAMILY),
    )

    /** Tokens that are payment-app/rail noise and must not drive merchant matching in raw SMS text. */
    private val RAW_NOISE = setOf(
        "phonepe", "paytm", "googlepay", "gpay", "bhim", "cred", "razorpay", "navi", "fampay",
        "mobikwik", "freecharge", "google", "pay", "upi", "vpa", "ref", "refno", "txn", "bank",
    )

    fun lookup(counterparty: String, vpa: String?, rawText: String): Hit? {
        // 1) Counterparty + VPA handle are the strongest signals.
        val primaryText = buildString {
            append(counterparty)
            if (!vpa.isNullOrBlank()) {
                append(' ')
                append(vpa.substringBefore('@').replace(Regex("[._-]+"), " "))
            }
        }
        val primaryTokens = Text.tokens(primaryText)
        match(ENTRIES, primaryTokens)?.let { return it.hit }

        // 2) Fall back to the raw message (e.g. merchant name only present in the narration).
        val cleanedRaw = rawText.lowercase()
            .replace("amazon pay", " wallet ")
            .replace("google pay", " wallet ")
            .replace("phonepe wallet", " wallet ")
        val rawTokens = Text.tokens(cleanedRaw).filterNot { it in RAW_NOISE }
        return match(ENTRIES, rawTokens)?.hit
    }

    private fun match(entries: List<Entry>, tokens: List<String>): Entry? {
        if (tokens.isEmpty()) return null
        for (entry in entries) {
            for (keyword in entry.keywords) {
                val kwTokens = Text.tokens(keyword)
                if (kwTokens.isEmpty()) continue
                if (matchesTokens(tokens, kwTokens)) return entry
            }
        }
        return null
    }

    private fun matchesTokens(tokens: List<String>, kw: List<String>): Boolean {
        if (kw.size == 1) {
            val k = kw[0]
            if (k.length < 2) return false
            return tokens.any { t ->
                t == k || (k.length >= 5 && t.length > k.length && t.contains(k))
            }
        }
        // phrase: contiguous token sequence
        outer@ for (i in 0..tokens.size - kw.size) {
            for (j in kw.indices) {
                if (tokens[i + j] != kw[j]) continue@outer
            }
            return true
        }
        return false
    }
}
