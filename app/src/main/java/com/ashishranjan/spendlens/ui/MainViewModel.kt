package com.ashishranjan.spendlens.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ashishranjan.spendlens.SpendLensApp
import com.ashishranjan.spendlens.data.SpendLensRepository
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.engine.Text
import com.ashishranjan.spendlens.model.CategoryCatalog
import com.ashishranjan.spendlens.model.CategoryOption
import com.ashishranjan.spendlens.model.Rule
import com.ashishranjan.spendlens.model.Txn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: SpendLensRepository = (app as SpendLensApp).repository

    data class ScanProgress(
        val running: Boolean = false,
        val scanned: Int = 0,
        val imported: Int = 0,
    )

    data class Message(val text: String, val id: Long = System.nanoTime())

    data class UiState(
        val loaded: Boolean = false,
        val txns: List<Txn> = emptyList(),
        val rules: List<Rule> = emptyList(),
        val budgetPaise: Long = 0L,
        val onboarded: Boolean = false,
        val selectedMonth: YearMonth = YearMonth.now(),
        val smsGranted: Boolean = false,
        val notifGranted: Boolean = false,
        val notifBannerDismissed: Boolean = false,
        val scan: ScanProgress = ScanProgress(),
        val lastScanAt: Long = 0L,
        val lastScanMsgs: Int = 0,
        val lastScanImported: Int = 0,
        val message: Message? = null,
    ) {
        val pendingReview: List<Txn> get() = txns.filter { it.needsReview }
        val pendingCount: Int get() = txns.count { it.needsReview }
    }

    private data class Snapshot(
        val txns: List<Txn>,
        val rules: List<Rule>,
        val budgetPaise: Long,
        val onboarded: Boolean,
        val smsGranted: Boolean,
        val notifGranted: Boolean,
        val notifBannerDismissed: Boolean,
        val lastScanAt: Long,
        val lastScanMsgs: Int,
        val lastScanImported: Int,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.changes.collect { refresh() }
        }
        refresh()
    }

    // ---------------------------------------------------------------- loading

    private fun readSnapshot(): Snapshot {
        val scan = repo.lastScanInfo()
        return Snapshot(
            txns = repo.allTxns(),
            rules = repo.rules(),
            budgetPaise = repo.budgetPaise(),
            onboarded = repo.isOnboarded(),
            smsGranted = hasSmsPermission(),
            notifGranted = hasNotifAccess(),
            notifBannerDismissed = repo.isNotifBannerDismissed(),
            lastScanAt = scan.lastScanAt,
            lastScanMsgs = scan.scannedMessages,
            lastScanImported = scan.imported,
        )
    }

    private fun hasSmsPermission(): Boolean {
        val ctx = getApplication<Application>()
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasNotifAccess(): Boolean {
        val ctx = getApplication<Application>()
        return NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    }

    /** Re-reads everything from the local database and permission state. */
    fun refresh() {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) { readSnapshot() }
            val nowMonth = YearMonth.now()
            _state.update { cur ->
                cur.copy(
                    loaded = true,
                    txns = snap.txns,
                    rules = snap.rules,
                    budgetPaise = snap.budgetPaise,
                    onboarded = snap.onboarded,
                    selectedMonth = if (cur.selectedMonth > nowMonth) nowMonth else cur.selectedMonth,
                    smsGranted = snap.smsGranted,
                    notifGranted = snap.notifGranted,
                    notifBannerDismissed = snap.notifBannerDismissed,
                    lastScanAt = snap.lastScanAt,
                    lastScanMsgs = snap.lastScanMsgs,
                    lastScanImported = snap.lastScanImported,
                )
            }
        }
    }

    private fun post(text: String) {
        _state.update { it.copy(message = Message(text)) }
    }

    fun consumeMessage(id: Long) {
        _state.update { if (it.message?.id == id) it.copy(message = null) else it }
    }

    // ---------------------------------------------------------------- onboarding & prefs

    fun completeOnboarding() {
        repo.setOnboarded(true)
        _state.update { it.copy(onboarded = true) }
    }

    fun dismissNotifBanner() {
        repo.dismissNotifBanner()
        _state.update { it.copy(notifBannerDismissed = true) }
    }

    fun setMonth(month: YearMonth) {
        if (month <= YearMonth.now()) {
            _state.update { it.copy(selectedMonth = month) }
        }
    }

    // ---------------------------------------------------------------- inbox & categories

    /** Confirms the suggested category as-is. Saves a rule so future payments are automatic. */
    fun confirmSuggestion(txn: Txn) {
        val option = CategoryCatalog.optionFor(txn.movement, txn.category)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setUserCategory(txn, option) }
            refresh()
            post("Confirmed ${option.label} for ${txn.counterparty}. SpendLens will remember this.")
        }
    }

    fun setCategory(txn: Txn, option: CategoryOption) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setUserCategory(txn, option) }
            refresh()
            val willRemember = Text.ruleNameKey(txn.counterparty) != null || txn.vpa != null
            post(
                if (willRemember) "Marked as ${option.label}. SpendLens will remember this for ${txn.counterparty}."
                else "Marked as ${option.label}."
            )
        }
    }

    fun deleteTxn(txn: Txn) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteTxn(txn.id) }
            refresh()
            post("Payment deleted.")
        }
    }

    fun deleteRule(rule: Rule) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteRule(rule.id) }
            refresh()
            post("Rule removed for ${rule.label}. New payments will be guessed again.")
        }
    }

    // ---------------------------------------------------------------- budget & manual add

    /** [rupees] == null removes the budget. */
    fun saveBudget(rupees: Long?) {
        viewModelScope.launch {
            val paise = (rupees ?: 0L) * 100L
            withContext(Dispatchers.IO) { repo.setBudgetPaise(paise) }
            refresh()
            post(if (paise <= 0L) "Monthly budget removed." else "Monthly budget set to ${Format.inr(paise)}.")
        }
    }

    fun addManual(amountPaise: Long, counterparty: String, option: CategoryOption) {
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) { repo.addManual(amountPaise, counterparty, option) }
            refresh()
            if (id == -1L) post("Couldn't add that payment. Check the amount and try again.")
            else post("Added ${Format.inr(amountPaise)} · ${option.label}")
        }
    }

    // ---------------------------------------------------------------- SMS inbox scan

    fun startScan() {
        val cur = _state.value
        if (cur.scan.running) return
        if (!cur.smsGranted) {
            post("Allow SMS access first, then scan your inbox.")
            return
        }
        _state.update { it.copy(scan = ScanProgress(running = true)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.scanSmsInbox { scanned, imported ->
                    _state.update { s -> s.copy(scan = s.scan.copy(running = true, scanned = scanned, imported = imported)) }
                }
            }
            _state.update { it.copy(scan = ScanProgress(running = false)) }
            refresh()
            post(scanSummary(result))
        }
    }

    private fun scanSummary(r: SpendLensRepository.ScanResult): String = when {
        r.scannedMessages == 0 -> "No SMS messages found on this phone."
        r.imported == 0 && r.updated == 0 ->
            "Checked ${Format.groupIndian(r.scannedMessages.toLong())} messages · no new payments found."
        else -> buildString {
            append("Checked ${Format.groupIndian(r.scannedMessages.toLong())} messages · ")
            append("${r.imported} payment${if (r.imported == 1) "" else "s"} added")
            if (r.updated > 0) append(", ${r.updated} updated")
        }
    }

    // ---------------------------------------------------------------- reset

    fun clearAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.clearAllData() }
            refresh()
            post("All payments and learned rules were deleted from this phone.")
        }
    }
}
