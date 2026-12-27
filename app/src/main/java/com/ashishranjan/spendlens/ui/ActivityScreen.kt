package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import java.time.LocalDate
import java.time.YearMonth

private enum class ActivityFilter(val label: String) {
    THIS_MONTH("This month"),
    ALL("All time"),
    REVIEW("Needs review"),
}

@Composable
fun ActivityScreen(
    txns: List<Txn>,
    smsGranted: Boolean,
    scanning: Boolean,
    onEditTxn: (Txn) -> Unit,
    onAddManual: () -> Unit,
    onScan: () -> Unit,
    onAllowSms: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(ActivityFilter.THIS_MONTH.name) }
    val filter = ActivityFilter.valueOf(filterName)
    val nowMonth = YearMonth.now()

    val monthCount = remember(txns, nowMonth) {
        txns.count { YearMonth.from(Format.date(it.ts)) == nowMonth }
    }
    val reviewCount = remember(txns) { txns.count { it.needsReview } }

    val filtered = remember(txns, query, filter, nowMonth) {
        val q = query.trim().lowercase()
        txns.filter { t ->
            val passes = when (filter) {
                ActivityFilter.THIS_MONTH -> YearMonth.from(Format.date(t.ts)) == nowMonth
                ActivityFilter.ALL -> true
                ActivityFilter.REVIEW -> t.needsReview
            }
            if (!passes) return@filter false
            if (q.isEmpty()) return@filter true
            t.counterparty.lowercase().contains(q) ||
                t.vpa?.lowercase()?.contains(q) == true ||
                t.category.lowercase().contains(q) ||
                t.rawText.lowercase().contains(q) ||
                t.via?.lowercase()?.contains(q) == true ||
                t.refId?.lowercase()?.contains(q) == true
        }
    }
    val groups = remember(filtered) {
        filtered.groupBy { Format.date(it.ts) }
            .toList()
            .sortedByDescending { it.first }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = "Activity",
                    subtitle = if (txns.isEmpty()) "Your payments will show up here."
                    else "${txns.size} payment${if (txns.size != 1) "s" else ""} stored on this phone.",
                )
            }
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp),
                    placeholder = {
                        Text("Search merchant, category, text…", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPill(
                        label = ActivityFilter.THIS_MONTH.label,
                        selected = filter == ActivityFilter.THIS_MONTH,
                        onClick = { filterName = ActivityFilter.THIS_MONTH.name },
                    )
                    FilterPill(
                        label = ActivityFilter.ALL.label,
                        selected = filter == ActivityFilter.ALL,
                        onClick = { filterName = ActivityFilter.ALL.name },
                    )
                    FilterPill(
                        label = if (reviewCount > 0) "Needs review · $reviewCount" else "Needs review",
                        selected = filter == ActivityFilter.REVIEW,
                        onClick = { filterName = ActivityFilter.REVIEW.name },
                        highlight = reviewCount > 0 && filter != ActivityFilter.REVIEW,
                    )
                }
            }
            if (txns.isNotEmpty()) {
                item(key = "count") {
                    Text(
                        text = "${filtered.size} of ${txns.size} payment${if (txns.size != 1) "s" else ""}" +
                            if (filter == ActivityFilter.THIS_MONTH) " · ${Format.monthName(nowMonth)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 2.dp),
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    when {
                        txns.isEmpty() -> EmptyState(
                            emoji = "🧾",
                            title = "No payments yet",
                            body = "Scan your bank SMS inbox to pull in past UPI and card payments, or tap “Add cash” to record a cash expense by hand.",
                            action = {
                                Button(
                                    onClick = if (smsGranted) onScan else onAllowSms,
                                    enabled = !scanning,
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(
                                        imageVector = if (smsGranted) Icons.Rounded.Refresh else Icons.Rounded.Sms,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (smsGranted) "Scan SMS inbox" else "Allow SMS access")
                                }
                            },
                        )
                        query.isNotBlank() -> EmptyState(
                            emoji = "🔍",
                            title = "No matches",
                            body = "Nothing matches “$query” in this view. Try a different name, category or part of the message.",
                            action = {
                                TextButton(onClick = { query = "" }) { Text("Clear search") }
                            },
                        )
                        filter == ActivityFilter.REVIEW -> EmptyState(
                            emoji = "✅",
                            title = "Nothing to review",
                            body = "Every payment in this view is already categorised. Uncertain payments will appear here.",
                            action = {
                                TextButton(onClick = { filterName = ActivityFilter.ALL.name }) { Text("Show all payments") }
                            },
                        )
                        else -> EmptyState(
                            emoji = "📭",
                            title = "No payments this month",
                            body = "Nothing has been recorded for ${Format.monthName(nowMonth)} yet. Older payments are under “All time”.",
                            action = {
                                TextButton(onClick = { filterName = ActivityFilter.ALL.name }) { Text("Show all payments") }
                            },
                        )
                    }
                }
            } else {
                groups.forEach { (date, list) ->
                    item(key = "day_${date.toEpochDay()}") { DayHeader(date = date, txns = list) }
                    item(key = "list_${date.toEpochDay()}") {
                        SpendLensCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            list.forEachIndexed { index, txn ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                                    )
                                }
                                TxnRow(txn = txn, onClick = { onEditTxn(txn) })
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddManual,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add cash", fontWeight = FontWeight.SemiBold) },
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    val bg: Color = when {
        selected -> MaterialTheme.colorScheme.primary
        highlight -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surface
    }
    val fg: Color = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        highlight -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun DayHeader(date: LocalDate, txns: List<Txn>) {
    val spent = txns
        .filter { it.direction == Direction.DEBIT && it.movement == Movement.EXPENSE }
        .sumOf { it.amountPaise }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = Format.dayLabel(date),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (spent > 0L) {
            Text(
                text = "${Format.inr(spent)} spent",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
