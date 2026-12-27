package com.ashishranjan.spendlens.data

import android.content.Context
import android.provider.Telephony
import com.ashishranjan.spendlens.engine.Categorizer
import com.ashishranjan.spendlens.engine.ParsedTxn
import com.ashishranjan.spendlens.engine.Recurring
import com.ashishranjan.spendlens.engine.SmsParser
import com.ashishranjan.spendlens.engine.Text
import com.ashishranjan.spendlens.model.CategoryOption
import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Rule
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.model.TxnSource
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Single entry point for everything data related: ingesting parsed payments, deduping SMS vs
 * notification, learning rules, scanning the SMS inbox and saving preferences.
 */
class SpendLensRepository(context: Context, private val db: SpendLensDb) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private val zone: ZoneId get() = ZoneId.systemDefault()

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    /** Emits whenever background capture (SMS receiver / notification listener) changes stored data. */
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    /** Called by the SMS receiver and notification listener after ingesting a payment. */
    fun notifyChanged() {
        _changes.tryEmit(Unit)
    }

    enum class IngestOutcome { INSERTED, ENRICHED, DUPLICATE }

    data class ScanResult(
        val scannedMessages: Int,
        val imported: Int,
        val updated: Int,
        val duplicatesSkipped: Int,
    )

    data class ScanInfo(val lastScanAt: Long, val scannedMessages: Int, val imported: Int)

    // ---------------------------------------------------------------- preferences

    fun isOnboarded(): Boolean = prefs.getBoolean(KEY_ONBOARDED, false)
    fun setOnboarded(value: Boolean) = prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()

    fun budgetPaise(): Long = prefs.getLong(KEY_BUDGET_PAISE, 0L)
    fun setBudgetPaise(paise: Long) = prefs.edit().putLong(KEY_BUDGET_PAISE, paise.coerceAtLeast(0L)).apply()

    fun isNotifBannerDismissed(): Boolean = prefs.getBoolean(KEY_NOTIF_BANNER, false)
    fun dismissNotifBanner() = prefs.edit().putBoolean(KEY_NOTIF_BANNER, true).apply()

    fun txnCount(): Int = synchronized(lock) { db.txnCount() }

    fun lastScanInfo(): ScanInfo = ScanInfo(
        lastScanAt = prefs.getLong(KEY_LAST_SCAN_AT, 0L),
        scannedMessages = prefs.getInt(KEY_LAST_SCAN_MSGS, 0),
        imported = prefs.getInt(KEY_LAST_SCAN_IMPORTED, 0),
    )

    // ---------------------------------------------------------------- reads

    fun allTxns(): List<Txn> = synchronized(lock) { db.allTxns() }
    fun rules(): List<Rule> = synchronized(lock) { db.rules() }

    // ---------------------------------------------------------------- ingest

    /**
     * Store a parsed payment. Handles fingerprint duplicates and SMS <-> notification dedupe
     * (same amount & direction within 5 minutes). A notification with a cleaner merchant name
     * can enrich an SMS record that had only a VPA or "QR Merchant".
     */
    fun ingest(parsed: ParsedTxn, applyRecurring: Boolean = true): IngestOutcome = synchronized(lock) {
        if (db.findByFingerprint(parsed.fingerprint) != null) return IngestOutcome.DUPLICATE

        val existing = db.findDuplicate(
            direction = parsed.direction,
            amountPaise = parsed.amountPaise,
            ts = parsed.ts,
            source = parsed.source,
            windowMs = DEDUPE_WINDOW_MS,
            matchSameSource = parsed.source == TxnSource.NOTIF,
        )
        if (existing != null) {
            if (parsed.source == TxnSource.NOTIF && existing.source == TxnSource.SMS) {
                return enrichFromNotification(existing, parsed)
            }
            return IngestOutcome.DUPLICATE
        }

        val draft = Categorizer.TxnDraft(
            direction = parsed.direction,
            amountPaise = parsed.amountPaise,
            ts = parsed.ts,
            counterparty = parsed.counterparty,
            vpa = parsed.vpa,
            rawText = parsed.rawText,
        )
        val cls = Categorizer.categorize(draft, db.rules(), zone)
        val txn = Txn(
            fingerprint = parsed.fingerprint,
            direction = parsed.direction,
            amountPaise = parsed.amountPaise,
            ts = parsed.ts,
            counterparty = parsed.counterparty,
            vpa = parsed.vpa,
            refId = parsed.refId,
            via = parsed.via,
            source = parsed.source,
            rawText = parsed.rawText,
            movement = cls.movement,
            category = cls.category,
            categorySource = cls.categorySource,
            confidence = cls.confidence,
            needsReview = cls.needsReview,
        )
        val id = db.insertTxn(txn)
        if (id == -1L) return IngestOutcome.DUPLICATE
        if (applyRecurring) applyRecurringGuesses()
        IngestOutcome.INSERTED
    }

    private fun enrichFromNotification(existing: Txn, parsed: ParsedTxn): IngestOutcome {
        val existingNameGeneric = Text.isGenericName(existing.counterparty) ||
            existing.counterparty.contains('@') ||
            existing.counterparty.equals("UPI User", ignoreCase = true)
        val newNameUseful = !Text.isGenericName(parsed.counterparty) && !parsed.counterparty.equals("UPI User", ignoreCase = true)
        val useNewName = existingNameGeneric && newNameUseful
        val newVpa = existing.vpa ?: parsed.vpa
        val newVia = existing.via ?: parsed.via
        if (!useNewName && newVpa == existing.vpa && newVia == existing.via) {
            return IngestOutcome.DUPLICATE
        }
        val updated = existing.copy(
            counterparty = if (useNewName) parsed.counterparty else existing.counterparty,
            vpa = newVpa,
            via = newVia,
        )
        db.updateEnrichment(updated.id, updated.counterparty, updated.vpa, updated.via)

        // Re-run auto classification only when the user hasn't already confirmed this payment.
        if (existing.categorySource == CategorySource.NONE ||
            existing.categorySource == CategorySource.BEHAVIOR ||
            existing.categorySource == CategorySource.DICT ||
            existing.categorySource == CategorySource.RECURRING
        ) {
            val cls = Categorizer.categorize(
                Categorizer.TxnDraft(
                    updated.direction, updated.amountPaise, updated.ts,
                    updated.counterparty, updated.vpa, updated.rawText,
                ),
                db.rules(),
                zone,
            )
            db.updateClassification(updated.id, cls.movement, cls.category, cls.categorySource, cls.confidence, cls.needsReview)
        }
        return IngestOutcome.ENRICHED
    }

    /**
     * Applies "looks monthly" guesses (rent to a person, household help) to pending transactions.
     * Never touches confirmed (USER / RULE), dictionary or already-recurring records.
     */
    fun applyRecurringGuesses() {
        synchronized(lock) {
            val all = db.allTxns()
            val guesses = Recurring.pendingGuesses(all, LocalDate.now(), zone)
            if (guesses.isEmpty()) return@synchronized
            for (t in all) {
                if (t.direction != Direction.DEBIT || t.movement != Movement.EXPENSE || !t.needsReview) continue
                if (t.categorySource != CategorySource.NONE && t.categorySource != CategorySource.BEHAVIOR) continue
                val key = Text.ruleNameKey(t.counterparty) ?: continue
                val guess = guesses[key] ?: continue
                db.updateClassification(t.id, Movement.EXPENSE, guess.category, CategorySource.RECURRING, guess.confidence, needsReview = true)
            }
        }
    }

    // ---------------------------------------------------------------- user actions

    /**
     * Confirms / changes the category of a transaction. Saves a learned rule for this counterparty
     * (name key and VPA) and applies it to other pending payments from the same counterparty.
     */
    fun setUserCategory(
        txn: Txn,
        option: CategoryOption,
        applyToSimilar: Boolean = true,
        saveRule: Boolean = true,
    ) = synchronized(lock) {
        val now = System.currentTimeMillis()
        val nameKey = Text.ruleNameKey(txn.counterparty)
        val vpa = txn.vpa?.lowercase()?.trim()?.takeIf { it.isNotEmpty() }

        db.updateClassification(txn.id, option.movement, option.category, CategorySource.USER, 1.0, needsReview = false)

        if (applyToSimilar) {
            val pending = db.allTxns().filter {
                it.id != txn.id && it.needsReview && it.categorySource != CategorySource.USER && it.direction == txn.direction
            }
            for (p in pending) {
                val sameName = nameKey != null && Text.ruleNameKey(p.counterparty) == nameKey
                val sameVpa = vpa != null && p.vpa?.lowercase()?.trim() == vpa
                if (sameName || sameVpa) {
                    db.updateClassification(p.id, option.movement, option.category, CategorySource.USER, 1.0, needsReview = false)
                }
            }
        }

        if (saveRule && (nameKey != null || vpa != null)) {
            db.upsertRule(
                nameKey = nameKey,
                vpa = vpa,
                movement = option.movement,
                category = option.category,
                label = txn.counterparty,
                createdAt = now,
            )
        }
    }

    fun deleteTxn(id: Long) = synchronized(lock) {
        db.deleteTxn(id)
    }

    fun deleteRule(id: Long) = synchronized(lock) {
        db.deleteRule(id)
    }

    /** Adds a manual entry (usually cash). Returns the new transaction id, or -1 if it failed. */
    fun addManual(amountPaise: Long, counterparty: String, option: CategoryOption): Long = synchronized(lock) {
        if (amountPaise <= 0L) return -1L
        val name = counterparty.trim().ifEmpty { "Cash" }
        val now = System.currentTimeMillis()
        val txn = Txn(
            fingerprint = "manual:${UUID.randomUUID()}",
            direction = Direction.DEBIT,
            amountPaise = amountPaise,
            ts = now,
            counterparty = Text.smartTitle(name),
            vpa = null,
            refId = null,
            via = "Manual",
            source = TxnSource.MANUAL,
            rawText = "Added manually",
            movement = option.movement,
            category = option.category,
            categorySource = CategorySource.USER,
            confidence = 1.0,
            needsReview = false,
            createdAt = now,
        )
        val id = db.insertTxn(txn)
        if (id != -1L) {
            val key = Text.ruleNameKey(txn.counterparty)
            if (key != null && !name.equals("cash", ignoreCase = true)) {
                db.upsertRule(key, null, option.movement, option.category, txn.counterparty, now)
            }
        }
        id
    }

    // ---------------------------------------------------------------- SMS inbox scan

    /**
     * Reads existing bank SMS messages and imports every payment it can recognise.
     * Safe to run repeatedly: fingerprints and amount/time dedupe skip what is already stored.
     */
    fun scanSmsInbox(onProgress: (scanned: Int, imported: Int) -> Unit = { _, _ -> }): ScanResult = synchronized(lock) {
        var scanned = 0
        var imported = 0
        var updated = 0
        var duplicates = 0

        val projection = arrayOf("_id", "address", "body", "date")
        val resolver = appContext.contentResolver
        val cursor = resolver.query(Telephony.Sms.Inbox.CONTENT_URI, projection, null, null, "date DESC")
            ?: return ScanResult(0, 0, 0, 0)
        cursor.use { c ->
            val iAddress = c.getColumnIndexOrThrow("address")
            val iBody = c.getColumnIndexOrThrow("body")
            val iDate = c.getColumnIndexOrThrow("date")
            while (c.moveToNext()) {
                val body = c.getString(iBody) ?: continue
                val sender = c.getString(iAddress)
                val date = c.getLong(iDate)
                scanned++
                if (scanned % 50 == 0) onProgress(scanned, imported)
                val parsed = SmsParser.parse(body, sender, date) ?: continue
                when (ingest(parsed, applyRecurring = false)) {
                    IngestOutcome.INSERTED -> imported++
                    IngestOutcome.ENRICHED -> updated++
                    IngestOutcome.DUPLICATE -> duplicates++
                }
            }
        }
        applyRecurringGuesses()
        onProgress(scanned, imported)
        prefs.edit()
            .putLong(KEY_LAST_SCAN_AT, System.currentTimeMillis())
            .putInt(KEY_LAST_SCAN_MSGS, scanned)
            .putInt(KEY_LAST_SCAN_IMPORTED, imported)
            .apply()
        ScanResult(scanned, imported, updated, duplicates)
    }

    // ---------------------------------------------------------------- reset

    fun clearAllData() = synchronized(lock) {
        db.clearAll()
        prefs.edit()
            .remove(KEY_LAST_SCAN_AT)
            .remove(KEY_LAST_SCAN_MSGS)
            .remove(KEY_LAST_SCAN_IMPORTED)
            .apply()
    }

    companion object {
        const val DEDUPE_WINDOW_MS = 5 * 60 * 1000L

        private const val PREFS_NAME = "spendlens_prefs"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_BUDGET_PAISE = "budget_paise"
        private const val KEY_NOTIF_BANNER = "notif_banner_dismissed"
        private const val KEY_LAST_SCAN_AT = "last_scan_at"
        private const val KEY_LAST_SCAN_MSGS = "last_scan_messages"
        private const val KEY_LAST_SCAN_IMPORTED = "last_scan_imported"
    }
}
