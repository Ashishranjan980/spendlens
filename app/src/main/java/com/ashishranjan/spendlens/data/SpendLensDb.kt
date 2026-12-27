package com.ashishranjan.spendlens.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Rule
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.model.TxnSource

/** Plain SQLite storage. Everything lives in one local database file; no network involved. */
class SpendLensDb(context: Context) : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE txns (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fingerprint TEXT NOT NULL UNIQUE,
                direction TEXT NOT NULL,
                amount_paise INTEGER NOT NULL,
                ts INTEGER NOT NULL,
                counterparty TEXT NOT NULL,
                vpa TEXT,
                ref_id TEXT,
                via TEXT,
                source TEXT NOT NULL,
                raw_text TEXT NOT NULL,
                movement TEXT NOT NULL,
                category TEXT NOT NULL,
                category_source TEXT NOT NULL,
                confidence REAL NOT NULL,
                needs_review INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_txns_ts ON txns(ts)")
        db.execSQL("CREATE INDEX idx_txns_review ON txns(needs_review)")
        db.execSQL(
            """
            CREATE TABLE rules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name_key TEXT,
                vpa TEXT,
                movement TEXT NOT NULL,
                category TEXT NOT NULL,
                label TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_rules_name ON rules(name_key)")
        db.execSQL("CREATE INDEX idx_rules_vpa ON rules(vpa)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // First release; future migrations go here.
    }

    // ---------------------------------------------------------------- transactions

    fun insertTxn(txn: Txn): Long {
        val values = ContentValues().apply {
            put("fingerprint", txn.fingerprint)
            put("direction", txn.direction.name)
            put("amount_paise", txn.amountPaise)
            put("ts", txn.ts)
            put("counterparty", txn.counterparty)
            put("vpa", txn.vpa)
            put("ref_id", txn.refId)
            put("via", txn.via)
            put("source", txn.source.name)
            put("raw_text", txn.rawText)
            put("movement", txn.movement.name)
            put("category", txn.category)
            put("category_source", txn.categorySource.name)
            put("confidence", txn.confidence)
            put("needs_review", if (txn.needsReview) 1 else 0)
            put("created_at", txn.createdAt)
        }
        return writableDatabase.insertWithOnConflict(TXN_TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun findByFingerprint(fingerprint: String): Txn? {
        return readableDatabase.rawQuery("SELECT * FROM $TXN_TABLE WHERE fingerprint = ? LIMIT 1", arrayOf(fingerprint)).use { c ->
            if (c.moveToFirst()) c.toTxn() else null
        }
    }

    /**
     * Finds a likely duplicate of a payment arriving from another source (SMS vs notification)
     * within [windowMs]. When [matchSameSource] is true (notifications), identical amount+direction
     * notifications close together are also treated as the same payment.
     */
    fun findDuplicate(
        direction: Direction,
        amountPaise: Long,
        ts: Long,
        source: TxnSource,
        windowMs: Long,
        matchSameSource: Boolean,
    ): Txn? {
        val sql = buildString {
            append("SELECT * FROM $TXN_TABLE WHERE direction = ? AND amount_paise = ? AND ts BETWEEN ? AND ? ")
            if (!matchSameSource) append("AND source != ? ")
            append("ORDER BY ABS(ts - ?) ASC LIMIT 1")
        }
        val args = ArrayList<String>()
        args.add(direction.name)
        args.add(amountPaise.toString())
        args.add((ts - windowMs).toString())
        args.add((ts + windowMs).toString())
        if (!matchSameSource) args.add(source.name)
        args.add(ts.toString())
        return readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            if (c.moveToFirst()) c.toTxn() else null
        }
    }

    fun updateEnrichment(id: Long, counterparty: String, vpa: String?, via: String?) {
        val values = ContentValues().apply {
            put("counterparty", counterparty)
            put("vpa", vpa)
            put("via", via)
        }
        writableDatabase.update(TXN_TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    fun updateClassification(
        id: Long,
        movement: Movement,
        category: String,
        categorySource: CategorySource,
        confidence: Double,
        needsReview: Boolean,
    ) {
        val values = ContentValues().apply {
            put("movement", movement.name)
            put("category", category)
            put("category_source", categorySource.name)
            put("confidence", confidence)
            put("needs_review", if (needsReview) 1 else 0)
        }
        writableDatabase.update(TXN_TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTxn(id: Long) {
        writableDatabase.delete(TXN_TABLE, "id = ?", arrayOf(id.toString()))
    }

    fun allTxns(): List<Txn> {
        val out = ArrayList<Txn>()
        readableDatabase.rawQuery("SELECT * FROM $TXN_TABLE ORDER BY ts DESC, id DESC", null).use { c ->
            while (c.moveToNext()) out.add(c.toTxn())
        }
        return out
    }

    fun txnCount(): Int {
        return readableDatabase.rawQuery("SELECT COUNT(*) FROM $TXN_TABLE", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    // ---------------------------------------------------------------- rules

    fun rules(): List<Rule> {
        val out = ArrayList<Rule>()
        readableDatabase.rawQuery("SELECT * FROM $RULE_TABLE ORDER BY created_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) out.add(c.toRule())
        }
        return out
    }

    /**
     * Creates or updates the rule for a counterparty. A rule is identified by its normalized
     * name key when available, otherwise by its VPA (for QR-code merchants with no real name).
     */
    fun upsertRule(
        nameKey: String?,
        vpa: String?,
        movement: Movement,
        category: String,
        label: String,
        createdAt: Long,
    ) {
        require(nameKey != null || vpa != null) { "A rule needs a name or a VPA" }
        val db = writableDatabase
        var foundId: Long? = null
        var foundVpa: String? = null
        val c = if (nameKey != null) {
            db.rawQuery("SELECT id, vpa FROM $RULE_TABLE WHERE name_key = ? LIMIT 1", arrayOf(nameKey))
        } else {
            db.rawQuery("SELECT id, vpa FROM $RULE_TABLE WHERE vpa = ? LIMIT 1", arrayOf(vpa))
        }
        c.use {
            if (it.moveToFirst()) {
                foundId = it.getLong(0)
                foundVpa = if (it.isNull(1)) null else it.getString(1)
            }
        }
        val existingId = foundId
        if (existingId != null) {
            val values = ContentValues().apply {
                put("name_key", nameKey)
                put("vpa", foundVpa ?: vpa)
                put("movement", movement.name)
                put("category", category)
                put("label", label)
                put("created_at", createdAt)
            }
            db.update(RULE_TABLE, values, "id = ?", arrayOf(existingId.toString()))
        } else {
            val values = ContentValues().apply {
                put("name_key", nameKey)
                put("vpa", vpa)
                put("movement", movement.name)
                put("category", category)
                put("label", label)
                put("created_at", createdAt)
            }
            db.insertOrThrow(RULE_TABLE, null, values)
        }
    }

    fun deleteRule(id: Long) {
        writableDatabase.delete(RULE_TABLE, "id = ?", arrayOf(id.toString()))
    }

    // ---------------------------------------------------------------- reset

    fun clearAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TXN_TABLE, null, null)
            db.delete(RULE_TABLE, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---------------------------------------------------------------- mapping

    private fun Cursor.toTxn(): Txn {
        return Txn(
            id = getLong(getColumnIndexOrThrow("id")),
            fingerprint = getString(getColumnIndexOrThrow("fingerprint")),
            direction = enumOr(getString(getColumnIndexOrThrow("direction")), Direction.DEBIT),
            amountPaise = getLong(getColumnIndexOrThrow("amount_paise")),
            ts = getLong(getColumnIndexOrThrow("ts")),
            counterparty = getString(getColumnIndexOrThrow("counterparty")) ?: "Unknown",
            vpa = getStringOrNull("vpa"),
            refId = getStringOrNull("ref_id"),
            via = getStringOrNull("via"),
            source = enumOr(getString(getColumnIndexOrThrow("source")), TxnSource.MANUAL),
            rawText = getString(getColumnIndexOrThrow("raw_text")) ?: "",
            movement = enumOr(getString(getColumnIndexOrThrow("movement")), Movement.EXPENSE),
            category = getString(getColumnIndexOrThrow("category")) ?: "Other",
            categorySource = enumOr(getString(getColumnIndexOrThrow("category_source")), CategorySource.NONE),
            confidence = getDouble(getColumnIndexOrThrow("confidence")),
            needsReview = getInt(getColumnIndexOrThrow("needs_review")) != 0,
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
        )
    }

    private fun Cursor.toRule(): Rule {
        return Rule(
            id = getLong(getColumnIndexOrThrow("id")),
            nameKey = getStringOrNull("name_key"),
            vpa = getStringOrNull("vpa"),
            movement = enumOr(getString(getColumnIndexOrThrow("movement")), Movement.EXPENSE),
            category = getString(getColumnIndexOrThrow("category")) ?: "Other",
            label = getString(getColumnIndexOrThrow("label")) ?: "Rule",
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T {
        if (name == null) return fallback
        return try {
            enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }

    companion object {
        private const val DB_NAME = "spendlens.db"
        private const val DB_VERSION = 1
        private const val TXN_TABLE = "txns"
        private const val RULE_TABLE = "rules"
    }
}
