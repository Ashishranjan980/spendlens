package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.engine.Analytics
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.engine.Recurring
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.ui.theme.ExtraColors
import com.ashishranjan.spendlens.ui.theme.categoryStyle
import com.ashishranjan.spendlens.ui.theme.creditColor
import com.ashishranjan.spendlens.ui.theme.warningColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: MainViewModel.UiState,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenInbox: () -> Unit,
    onAllowSms: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onDismissNotifBanner: () -> Unit,
    onScan: () -> Unit,
    onEditBudget: () -> Unit,
    onAddManual: () -> Unit,
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val selectedMonth = state.selectedMonth

    val summary = remember(state.txns, selectedMonth, today) {
        Analytics.summary(state.txns, selectedMonth, today)
    }
    val series = remember(state.txns, selectedMonth, today) {
        Analytics.monthSeries(state.txns, selectedMonth, 6)
    }
    val recurring = remember(state.txns, today) {
        Recurring.detectCommitments(state.txns, today)
    }
    val notCounted = remember(summary) {
        buildList {
            if (summary.oneTimePaise > 0) add(
                NotCountedItem("One-time & setup", "Deposits, furniture, shifting", summary.oneTimePaise, Movement.ONE_TIME, Cats.SETUP, false)
            )
            if (summary.investmentPaise > 0) add(
                NotCountedItem("Investments", "SIPs, stocks, mutual funds", summary.investmentPaise, Movement.INVESTMENT, Cats.INVESTMENT, false)
            )
            if (summary.transferPaise > 0) add(
                NotCountedItem("Transfers out", "To people, card bills, wallet loads", summary.transferPaise, Movement.TRANSFER, Cats.TRANSFER, false)
            )
            if (summary.refundPaise > 0) add(
                NotCountedItem("Refunds", "Money returned to you", summary.refundPaise, Movement.REFUND, Cats.REFUND, true)
            )
            if (summary.incomePaise > 0) add(
                NotCountedItem("Income", "Salary and other money in", summary.incomePaise, Movement.INCOME, Cats.INCOME, true)
            )
        }
    }

    var showAllCategories by rememberSaveable(selectedMonth) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "top") { HomeTopBar(state.pendingCount, onOpenInbox) }
        item(key = "month") { MonthSelector(selectedMonth, currentMonth, onSelectMonth) }
        item(key = "hero") {
            HeroCard(
                summary = summary,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
            )
        }

        if (selectedMonth == currentMonth) {
            item(key = "budget") {
                BudgetCard(
                    budgetPaise = state.budgetPaise,
                    summary = summary,
                    month = selectedMonth,
                    today = today,
                    onEditBudget = onEditBudget,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
                )
            }
        }

        if (!state.smsGranted) {
            item(key = "sms_banner") {
                AllowSmsBanner(onAllowSms = onAllowSms, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
            }
        } else if (!state.notifGranted && !state.notifBannerDismissed) {
            item(key = "notif_banner") {
                NotifBanner(
                    onEnable = onOpenNotifSettings,
                    onDismiss = onDismissNotifBanner,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
                )
            }
        }

        if (state.scan.running) {
            item(key = "scan") {
                ScanProgressCard(
                    scanned = state.scan.scanned,
                    imported = state.scan.imported,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
                )
            }
        }

        if (state.txns.isEmpty()) {
            item(key = "get_started") {
                GetStartedCard(
                    smsGranted = state.smsGranted,
                    scanning = state.scan.running,
                    onScan = onScan,
                    onAllowSms = onAllowSms,
                    onAddManual = onAddManual,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                )
            }
        } else {
            if (notCounted.isNotEmpty()) {
                item(key = "not_counted") {
                    NotCountedCard(
                        items = notCounted,
                        monthLabel = if (summary.isCurrentMonth) "this month" else "in ${Format.monthShort(selectedMonth)}",
                    )
                }
            }

            if (summary.categories.isNotEmpty()) {
                item(key = "categories") {
                    CategoriesCard(
                        summary = summary,
                        showAll = showAllCategories,
                        onToggle = { showAllCategories = !showAllCategories },
                    )
                }
            } else {
                item(key = "no_spend") {
                    NoSpendCard(selectedMonth = selectedMonth, isCurrent = summary.isCurrentMonth)
                }
            }

            if (summary.topMerchants.isNotEmpty()) {
                item(key = "merchants") { TopMerchantsCard(merchants = summary.topMerchants) }
            }

            item(key = "trend") { TrendCard(series = series, selectedMonth = selectedMonth) }

            if (recurring.isNotEmpty()) {
                item(key = "recurring") { RecurringCard(patterns = recurring) }
            }
        }

        item(key = "footer") { HomeFooter() }
    }
}

// ---------------------------------------------------------------- top bar & month

@Composable
private fun HomeTopBar(pendingCount: Int, onOpenInbox: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "₹",
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "SpendLens",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (pendingCount > 0) {
            Pill(
                text = "$pendingCount to review",
                bg = MaterialTheme.colorScheme.secondaryContainer,
                fg = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenInbox,
            )
        }
    }
}

@Composable
private fun MonthSelector(
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    onSelectMonth: (YearMonth) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onSelectMonth(selectedMonth.minusMonths(1)) }) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous month",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = Format.monthName(selectedMonth),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (selectedMonth != currentMonth) {
                Text(
                    text = "Back to this month",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectMonth(currentMonth) }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        val canGoForward = selectedMonth < currentMonth
        IconButton(onClick = { onSelectMonth(selectedMonth.plusMonths(1)) }, enabled = canGoForward) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Next month",
                tint = if (canGoForward) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- hero

@Composable
private fun HeroCard(summary: Analytics.Summary, modifier: Modifier = Modifier) {
    val prevMonth = summary.month.minusMonths(1)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(
                Brush.linearGradient(
                    listOf(ExtraColors.HeroStart, ExtraColors.HeroMid, ExtraColors.HeroEnd)
                )
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 54.dp, y = (-64).dp)
                .size(190.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-40).dp, y = 54.dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(ExtraColors.HeroAmber.copy(alpha = 0.10f)),
        )
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (summary.isCurrentMonth) "SPENT THIS MONTH"
                    else "SPENT IN ${Format.monthShort(summary.month).uppercase(Locale.ENGLISH)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ExtraColors.HeroMuted,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.13f),
                    shadowElevation = 0.dp,
                ) {
                    Text(
                        text = if (summary.isCurrentMonth) "Day ${summary.daysElapsed} of ${summary.daysInMonth}"
                        else "Full month",
                        style = MaterialTheme.typography.labelSmall,
                        color = ExtraColors.HeroText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = Format.inr(summary.spendPaise),
                color = ExtraColors.HeroText,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                maxLines = 1,
            )
            Spacer(Modifier.height(8.dp))
            ComparisonLine(summary = summary, prevMonth = prevMonth)
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                val daily = if (summary.daysElapsed > 0) summary.spendPaise / summary.daysElapsed else 0L
                HeroStat(
                    label = "DAILY AVG",
                    value = Format.inr(daily),
                    modifier = Modifier.weight(1f),
                )
                if (summary.isCurrentMonth) {
                    HeroStat(
                        label = "PROJECTED",
                        value = summary.projectedPaise?.let { Format.inr(it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    HeroStat(
                        label = "TOP CATEGORY",
                        value = summary.categories.firstOrNull()?.category ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
                HeroStat(
                    label = "ONE-TIME",
                    value = Format.inr(summary.oneTimePaise),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ComparisonLine(summary: Analytics.Summary, prevMonth: YearMonth) {
    val prevShort = Format.monthShort(prevMonth)
    val delta = summary.deltaPercent
    val whenPart = if (summary.isCurrentMonth) "by this time in" else "in"
    val prevText = Format.inr(summary.previousSpendPaise)
    val (arrow, tint, text) = when {
        summary.previousSpendPaise == 0L && summary.spendPaise == 0L ->
            Triple("•", ExtraColors.HeroMuted, "No spending recorded yet")
        summary.previousSpendPaise == 0L ->
            Triple("•", ExtraColors.HeroMuted, "No spending $whenPart $prevShort to compare")
        delta == null ->
            Triple("•", ExtraColors.HeroMuted, "Compared with $prevText $whenPart $prevShort")
        abs(delta) < 0.5f ->
            Triple("•", ExtraColors.HeroMint, "About the same as $prevText $whenPart $prevShort")
        delta > 0f ->
            Triple("▲", ExtraColors.HeroCoral, "${abs(delta).roundToInt()}% more than $prevText $whenPart $prevShort")
        else ->
            Triple("▼", ExtraColors.HeroMint, "${abs(delta).roundToInt()}% less than $prevText $whenPart $prevShort")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = arrow, color = tint, fontSize = 11.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = ExtraColors.HeroText.copy(alpha = 0.92f),
            fontSize = 13.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ExtraColors.HeroMuted,
            letterSpacing = 0.8.sp,
            fontSize = 10.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = ExtraColors.HeroText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- budget

@Composable
private fun BudgetCard(
    budgetPaise: Long,
    summary: Analytics.Summary,
    month: YearMonth,
    today: LocalDate,
    onEditBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = Analytics.budgetStatus(budgetPaise, summary.spendPaise, month, today)
    if (budgetPaise <= 0L || status == null) {
        SpendLensCard(modifier = modifier, contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Set a monthly budget",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "See what is safe to spend each day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onEditBudget) { Text("Set budget") }
            }
        }
        return
    }

    val over = status.remainingPaise < 0
    val barColor = when {
        over -> MaterialTheme.colorScheme.error
        status.fractionUsed > 0.85f -> warningColor()
        else -> MaterialTheme.colorScheme.primary
    }
    SpendLensCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Monthly budget",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (over) Format.inr(status.overByPaise) else Format.inr(status.remainingPaise),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (over) "over budget" else "left of ${Format.inr(budgetPaise)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
            TextButton(onClick = onEditBudget) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
        }
        Spacer(Modifier.height(10.dp))
        ProgressBar(fraction = status.fractionUsed, color = barColor, height = 10.dp)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${Format.inr(summary.spendPaise)} spent so far",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (over) "Safe daily limit paused"
                else "${Format.inr(status.perDayPaise)}/day for ${status.daysLeft} day${if (status.daysLeft != 1) "s" else ""}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// ---------------------------------------------------------------- banners

@Composable
private fun AllowSmsBanner(onAllowSms: () -> Unit, modifier: Modifier = Modifier) {
    SpendLensCard(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                icon = Icons.Rounded.Sms,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                bg = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Turn on automatic tracking",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Allow SMS access so SpendLens can catch payments as they arrive and scan past bank alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    lineHeight = 16.sp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onAllowSms,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Allow SMS access")
        }
    }
}

@Composable
private fun NotifBanner(onEnable: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    SpendLensCard(modifier = modifier, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                icon = Icons.Rounded.Notifications,
                tint = MaterialTheme.colorScheme.primary,
                bg = MaterialTheme.colorScheme.primaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cleaner merchant names",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Allow notification access to read payment confirmations from Google Pay, PhonePe & Paytm. Bank SMS is enough to start.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = onEnable,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Enable") }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            ) { Text("Not now") }
        }
    }
}

@Composable
private fun ScanProgressCard(scanned: Int, imported: Int, modifier: Modifier = Modifier) {
    SpendLensCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                icon = Icons.Rounded.Refresh,
                tint = MaterialTheme.colorScheme.primary,
                bg = MaterialTheme.colorScheme.primaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Scanning your messages…",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Format.groupIndian(scanned.toLong())} checked · ${Format.groupIndian(imported.toLong())} payment${if (imported == 1) "" else "s"} found so far",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun GetStartedCard(
    smsGranted: Boolean,
    scanning: Boolean,
    onScan: () -> Unit,
    onAllowSms: () -> Unit,
    onAddManual: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SpendLensCard(modifier = modifier) {
        Text(
            text = "Start with your bank messages",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "SpendLens can read the bank SMS alerts already on this phone and pull out every UPI and card payment. Everything stays on the phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = if (smsGranted) onScan else onAllowSms,
                enabled = !scanning,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = if (smsGranted) Icons.Rounded.Refresh else Icons.Rounded.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (smsGranted) "Scan SMS" else "Allow SMS", maxLines = 1)
            }
            OutlinedButton(
                onClick = onAddManual,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add cash", maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Once SMS access is allowed, new payments are captured automatically as they happen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
        )
    }
}

// ---------------------------------------------------------------- not counted

private data class NotCountedItem(
    val label: String,
    val note: String,
    val amountPaise: Long,
    val movement: Movement,
    val category: String,
    val isCredit: Boolean,
)

@Composable
private fun NotCountedCard(items: List<NotCountedItem>, monthLabel: String) {
    val credit = creditColor()
    SectionTitle("Not counted as spending $monthLabel")
    SpendLensCard(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryBubble(item.movement, item.category, size = 36.dp, emojiSize = 16.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = (if (item.isCredit) "+" else "") + Format.inr(item.amountPaise),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (item.isCredit) credit else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- categories

@Composable
private fun CategoriesCard(
    summary: Analytics.Summary,
    showAll: Boolean,
    onToggle: () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val collapsedCount = 5
    val visible = if (showAll) summary.categories else summary.categories.take(collapsedCount)
    SectionTitle("Where it went")
    SpendLensCard(modifier = Modifier.padding(horizontal = 20.dp)) {
        visible.forEachIndexed { index, slice ->
            if (index > 0) Spacer(Modifier.height(14.dp))
            val style = categoryStyle(Movement.EXPENSE, slice.category)
            val barColor = if (dark) style.bg else style.fg
            Row(verticalAlignment = Alignment.Top) {
                CategoryBubble(Movement.EXPENSE, slice.category, size = 40.dp, emojiSize = 18.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = slice.category,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Format.inr(slice.amountPaise),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(
                        fraction = slice.fraction,
                        color = barColor,
                        height = 6.dp,
                        track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "${slice.count} payment${if (slice.count != 1) "s" else ""} · ${(slice.fraction * 100).roundToInt()}% of spending",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (summary.categories.size > collapsedCount) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (showAll) "Show fewer" else "Show all ${summary.categories.size} categories",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun NoSpendCard(selectedMonth: YearMonth, isCurrent: Boolean) {
    SpendLensCard(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                icon = Icons.Rounded.Info,
                tint = MaterialTheme.colorScheme.primary,
                bg = MaterialTheme.colorScheme.primaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrent) "No spending yet this month"
                    else "No spending recorded in ${Format.monthName(selectedMonth)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isCurrent) "Payments will appear here as your bank alerts arrive, or scan your SMS inbox."
                    else "If you spent money that month, the bank SMS alert may still be in your inbox — scan from Settings to pull it in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- top merchants

@Composable
private fun TopMerchantsCard(merchants: List<Analytics.MerchantSlice>) {
    SectionTitle("Top merchants")
    SpendLensCard(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        merchants.forEachIndexed { index, merchant ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = merchant.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${merchant.count} payment${if (merchant.count != 1) "s" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Format.inr(merchant.amountPaise),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 6-month trend

@Composable
private fun TrendCard(series: List<Analytics.MonthPoint>, selectedMonth: YearMonth) {
    val max = series.maxOfOrNull { it.spendPaise } ?: 0L
    val activeMonths = series.filter { it.spendPaise > 0L }
    val avg = if (activeMonths.isNotEmpty()) activeMonths.sumOf { it.spendPaise } / activeMonths.size else 0L

    SectionTitle("6-month trend")
    SpendLensCard(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            series.forEach { point ->
                val fraction = if (max > 0L) point.spendPaise.toFloat() / max.toFloat() else 0f
                val isSelected = point.month == selectedMonth
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (point.spendPaise > 0L) Format.compactInr(point.spendPaise) else "",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val barColor = when {
                            point.spendPaise == 0L -> MaterialTheme.colorScheme.outlineVariant
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .fillMaxHeight(if (point.spendPaise == 0L) 0.035f else fraction.coerceAtLeast(0.05f))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(barColor),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Format.monthShort(point.month),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (activeMonths.isEmpty()) "No spending recorded in these months yet."
            else "Average ${Format.inr(avg)} across months with spending. One-time costs and investments are not included.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
        )
    }
}

// ---------------------------------------------------------------- recurring

@Composable
private fun RecurringCard(patterns: List<Recurring.Pattern>) {
    val total = patterns.sumOf { it.amountPaise }
    val formatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH) }
    SectionTitle("Recurring commitments")
    SpendLensCard(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = "About ${Format.inr(total)} a month across ${patterns.size} repeating payment${if (patterns.size != 1) "s" else ""}, including SIPs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(6.dp))
        patterns.forEachIndexed { index, pattern ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryBubble(pattern.movement, pattern.category, size = 36.dp, emojiSize = 16.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pattern.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Monthly · ${pattern.count} payments · last ${pattern.lastDate.format(formatter)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Format.inr(pattern.amountPaise),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HomeFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "Everything is processed on this phone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}
