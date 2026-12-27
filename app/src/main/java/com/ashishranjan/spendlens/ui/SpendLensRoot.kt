package com.ashishranjan.spendlens.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.engine.Text
import com.ashishranjan.spendlens.model.CategoryCatalog
import com.ashishranjan.spendlens.model.Direction

enum class SpendLensTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    INBOX("Inbox", Icons.Rounded.Inbox),
    ACTIVITY("Activity", Icons.AutoMirrored.Rounded.ReceiptLong),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

private const val NO_ID = -1L

@Composable
fun SpendLensRoot(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val smsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.refresh() }

    val requestSms: () -> Unit = {
        smsLauncher.launch(
            arrayOf(
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
            )
        )
    }
    val openNotifSettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    // Snackbar for one-off messages (scan results, confirmations, deletes).
    val message = state.message
    LaunchedEffect(message?.id) {
        if (message != null) {
            val long = message.text.length > 62
            snackbarHostState.showSnackbar(
                message = message.text,
                withDismissAction = true,
                duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            vm.consumeMessage(message.id)
        }
    }

    when {
        !state.loaded -> LoadingScreen()
        !state.onboarded -> OnboardingScreen(
            smsGranted = state.smsGranted,
            notifGranted = state.notifGranted,
            onAllowSms = requestSms,
            onOpenNotifSettings = openNotifSettings,
            onDone = { vm.completeOnboarding() },
        )
        else -> {
            var tabName by rememberSaveable { mutableStateOf(SpendLensTab.HOME.name) }
            val tab = SpendLensTab.valueOf(tabName)

            var editTxnId by rememberSaveable { mutableLongStateOf(NO_ID) }
            var pickerTxnId by rememberSaveable { mutableLongStateOf(NO_ID) }
            var deleteTxnId by rememberSaveable { mutableLongStateOf(NO_ID) }
            var deleteRuleId by rememberSaveable { mutableLongStateOf(NO_ID) }
            var addSheetOpen by rememberSaveable { mutableStateOf(false) }
            var budgetDialogOpen by rememberSaveable { mutableStateOf(false) }
            var clearAllOpen by rememberSaveable { mutableStateOf(false) }

            BackHandler(enabled = tab != SpendLensTab.HOME) {
                tabName = SpendLensTab.HOME.name
            }

            val editingTxn = state.txns.firstOrNull { it.id == editTxnId }
            val pickingTxn = state.txns.firstOrNull { it.id == pickerTxnId }
            val deletingTxn = state.txns.firstOrNull { it.id == deleteTxnId }
            val deletingRule = state.rules.firstOrNull { it.id == deleteRuleId }

            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        SpendLensBottomBar(
                            tab = tab,
                            pendingCount = state.pendingCount,
                            onSelect = { tabName = it.name },
                        )
                    },
                ) { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(inner),
                    ) {
                        when (tab) {
                            SpendLensTab.HOME -> HomeScreen(
                                state = state,
                                onSelectMonth = vm::setMonth,
                                onOpenInbox = { tabName = SpendLensTab.INBOX.name },
                                onAllowSms = requestSms,
                                onOpenNotifSettings = openNotifSettings,
                                onDismissNotifBanner = vm::dismissNotifBanner,
                                onScan = vm::startScan,
                                onEditBudget = { budgetDialogOpen = true },
                                onAddManual = { addSheetOpen = true },
                            )

                            SpendLensTab.INBOX -> InboxScreen(
                                pending = state.pendingReview,
                                onConfirm = vm::confirmSuggestion,
                                onSetCategory = vm::setCategory,
                                onChangeCategory = { pickerTxnId = it.id },
                            )

                            SpendLensTab.ACTIVITY -> ActivityScreen(
                                txns = state.txns,
                                smsGranted = state.smsGranted,
                                scanning = state.scan.running,
                                onEditTxn = { editTxnId = it.id },
                                onAddManual = { addSheetOpen = true },
                                onScan = vm::startScan,
                                onAllowSms = requestSms,
                            )

                            SpendLensTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onRequestSms = requestSms,
                                onOpenNotifSettings = openNotifSettings,
                                onScan = vm::startScan,
                                onEditBudget = { budgetDialogOpen = true },
                                onDeleteRule = { deleteRuleId = it.id },
                                onClearAll = { clearAllOpen = true },
                            )
                        }
                    }
                }

                // ------------------------------------------------------------ sheets

                if (editingTxn != null) {
                    EditTxnSheet(
                        txn = editingTxn,
                        onPickCategory = { option ->
                            editTxnId = NO_ID
                            vm.setCategory(editingTxn, option)
                        },
                        onRequestDelete = {
                            deleteTxnId = editingTxn.id
                            editTxnId = NO_ID
                        },
                        onDismiss = { editTxnId = NO_ID },
                    )
                }

                if (pickingTxn != null) {
                    val options = if (pickingTxn.direction == Direction.CREDIT) {
                        CategoryCatalog.creditOptions
                    } else {
                        CategoryCatalog.debitOptions
                    }
                    val remembered = Text.ruleNameKey(pickingTxn.counterparty) != null || !pickingTxn.vpa.isNullOrBlank()
                    CategoryPickerSheet(
                        title = "Change category",
                        subtitle = "${pickingTxn.counterparty} · ${signedAmount(pickingTxn)} · ${Format.dateTime(pickingTxn.ts)}",
                        options = options,
                        selected = CategoryCatalog.optionFor(pickingTxn.movement, pickingTxn.category),
                        note = if (remembered) {
                            "Your choice is remembered for ${pickingTxn.counterparty} and applied to similar payments still waiting in the inbox."
                        } else null,
                        onPick = { option ->
                            pickerTxnId = NO_ID
                            vm.setCategory(pickingTxn, option)
                        },
                        onDismiss = { pickerTxnId = NO_ID },
                    )
                }

                if (addSheetOpen) {
                    AddManualSheet(
                        onSave = { amountPaise, name, option ->
                            addSheetOpen = false
                            vm.addManual(amountPaise, name, option)
                        },
                        onDismiss = { addSheetOpen = false },
                    )
                }

                // ------------------------------------------------------------ dialogs

                if (budgetDialogOpen) {
                    BudgetDialog(
                        currentPaise = state.budgetPaise,
                        onSave = { rupees ->
                            budgetDialogOpen = false
                            vm.saveBudget(rupees)
                        },
                        onDismiss = { budgetDialogOpen = false },
                    )
                }

                if (deletingTxn != null) {
                    ConfirmDialog(
                        title = "Delete this payment?",
                        message = "${deletingTxn.counterparty} · ${signedAmount(deletingTxn)} · ${Format.dateTime(deletingTxn.ts)}. It will be removed from your history and monthly totals. This cannot be undone.",
                        confirmLabel = "Delete",
                        onConfirm = {
                            deleteTxnId = NO_ID
                            vm.deleteTxn(deletingTxn)
                        },
                        onDismiss = { deleteTxnId = NO_ID },
                    )
                }

                if (deletingRule != null) {
                    ConfirmDialog(
                        title = "Delete this rule?",
                        message = "New payments from ${deletingRule.label} will be guessed again instead of always marked ${deletingRule.category}. Payments already categorised stay as they are.",
                        confirmLabel = "Delete rule",
                        onConfirm = {
                            deleteRuleId = NO_ID
                            vm.deleteRule(deletingRule)
                        },
                        onDismiss = { deleteRuleId = NO_ID },
                    )
                }

                if (clearAllOpen) {
                    ConfirmDialog(
                        title = "Clear all data?",
                        message = "This deletes all ${state.txns.size} payments and ${state.rules.size} learned rules from this phone. Your budget and permissions stay. This cannot be undone.",
                        confirmLabel = "Delete everything",
                        onConfirm = {
                            clearAllOpen = false
                            vm.clearAllData()
                        },
                        onDismiss = { clearAllOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "₹",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                )
            }
            Text(
                text = "SpendLens",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun SpendLensBottomBar(
    tab: SpendLensTab,
    pendingCount: Int,
    onSelect: (SpendLensTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        SpendLensTab.entries.forEach { item ->
            NavigationBarItem(
                selected = tab == item,
                onClick = { onSelect(item) },
                icon = {
                    if (item == SpendLensTab.INBOX && pendingCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                ) {
                                    Text(if (pendingCount > 99) "99+" else pendingCount.toString())
                                }
                            }
                        ) {
                            Icon(imageVector = item.icon, contentDescription = item.label)
                        }
                    } else {
                        Icon(imageVector = item.icon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
