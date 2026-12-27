package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.engine.Categorizer
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.model.CategoryOption
import com.ashishranjan.spendlens.model.CategorySource
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.ui.theme.creditColor

@Composable
fun InboxScreen(
    pending: List<Txn>,
    onConfirm: (Txn) -> Unit,
    onSetCategory: (Txn, CategoryOption) -> Unit,
    onChangeCategory: (Txn) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Review inbox",
                subtitle = if (pending.isEmpty()) "Nothing waiting for you right now."
                else "${pending.size} payment${if (pending.size != 1) "s" else ""} need a quick look. Confirm or fix the guess.",
            )
        }

        if (pending.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    emoji = "✅",
                    title = "Inbox zero",
                    body = "Every payment is sorted. When SpendLens is unsure about a new payment, it will wait here for a quick thumbs-up.",
                )
            }
            item(key = "how") { HowInboxWorksCard() }
        } else {
            items(items = pending, key = { it.id }) { txn ->
                InboxCard(
                    txn = txn,
                    onConfirm = { onConfirm(txn) },
                    onChange = { onChangeCategory(txn) },
                    onSetCategory = { option -> onSetCategory(txn, option) },
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InboxCard(
    txn: Txn,
    onConfirm: () -> Unit,
    onChange: () -> Unit,
    onSetCategory: (CategoryOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(txn.id) { mutableStateOf(false) }
    val credit = creditColor()
    val alternatives = remember(txn.id, txn.direction, txn.amountPaise, txn.movement, txn.category, txn.counterparty) {
        Categorizer.alternatives(txn.direction, txn.amountPaise, txn.movement, txn.category, txn.counterparty)
    }

    SpendLensCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        // ---- who / when / how much
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBubble(txn.movement, txn.category, size = 46.dp, emojiSize = 21.sp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = txn.counterparty,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Format.dateTime(txn.ts)} · ${viaLabel(txn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = signedAmount(txn),
                style = MaterialTheme.typography.titleMedium,
                color = if (txn.direction == Direction.CREDIT) credit else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- the suggestion
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Suggested",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                CategoryTag(txn.movement, txn.category)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = guessReason(txn.categorySource),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---- actions
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm")
            }
            OutlinedButton(
                onClick = onChange,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            ) {
                Text("Change")
            }
        }

        if (alternatives.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Or mark as",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                alternatives.forEach { option ->
                    AltChip(
                        emoji = option.emoji,
                        label = option.label,
                        onClick = { onSetCategory(option) },
                    )
                }
            }
        }

        // ---- original message
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 2.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (expanded) "Hide original message" else "Show original message",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = txn.rawText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp,
                    )
                    val meta = buildList {
                        txn.vpa?.takeIf { it.isNotBlank() }?.let { add("VPA: $it") }
                        txn.refId?.takeIf { it.isNotBlank() }?.let { add("Ref: $it") }
                    }
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = meta.joinToString("  ·  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun guessReason(source: CategorySource): String = when (source) {
    CategorySource.DICT -> "known merchant"
    CategorySource.RECURRING -> "looks monthly"
    CategorySource.BEHAVIOR -> "time-of-day guess"
    CategorySource.RULE -> "from your rule"
    CategorySource.USER -> "your pick"
    CategorySource.NONE -> "not sure yet"
}

@Composable
private fun HowInboxWorksCard() {
    SpendLensCard(
        modifier = Modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Text(
            text = "How the inbox helps",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        HowRow("👍", "Confirm", "if the suggestion looks right. SpendLens remembers that merchant.")
        Spacer(Modifier.height(10.dp))
        HowRow("✏️", "Change", "if it's off. Pick the right category and similar pending payments are fixed too.")
        Spacer(Modifier.height(10.dp))
        HowRow("⚡", "Quick chips", "mark a person as Transfer or Family & Friends in one tap.")
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Only uncertain payments appear here. Known merchants like Swiggy, Blinkit or Zerodha are filed automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun HowRow(emoji: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(text = emoji, fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
            )
        }
    }
}
