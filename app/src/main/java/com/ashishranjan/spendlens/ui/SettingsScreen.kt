package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.model.Rule
import com.ashishranjan.spendlens.ui.theme.creditColor

@Composable
fun SettingsScreen(
    state: MainViewModel.UiState,
    onRequestSms: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onScan: () -> Unit,
    onEditBudget: () -> Unit,
    onDeleteRule: (Rule) -> Unit,
    onClearAll: () -> Unit,
) {
    val credit = creditColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        ScreenHeader(
            title = "Settings",
            subtitle = "Private by design. Everything lives on this phone.",
        )

        // ------------------------------------------------------------ privacy
        SpendLensCard(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = null,
        ) {
            Row(verticalAlignment = Alignment.Top) {
                IconCircle(
                    icon = Icons.Rounded.Lock,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    bg = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nothing leaves this phone",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "SpendLens has no INTERNET permission, so it cannot upload your messages or payments anywhere. No account, no analytics, no ads — and Android backup is switched off.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        // ------------------------------------------------------------ capture
        SectionLabel("Automatic capture")
        SpendLensCard(
            modifier = Modifier.padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            StatusRow(
                icon = Icons.Rounded.Sms,
                title = "Bank SMS access",
                description = if (state.smsGranted) "Allowed. Bank alerts are captured as they arrive."
                else "Needed to capture payments and scan past alerts.",
                granted = state.smsGranted,
                actionLabel = if (state.smsGranted) "On" else "Allow",
                onClick = if (state.smsGranted) null else onRequestSms,
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            StatusRow(
                icon = Icons.Rounded.Notifications,
                title = "Notification access",
                description = if (state.notifGranted) "Allowed. Payment notifications sharpen merchant names."
                else "Reads payment confirmations from Google Pay, PhonePe & Paytm.",
                granted = state.notifGranted,
                actionLabel = if (state.notifGranted) "On" else "Open",
                onClick = onOpenNotifSettings,
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = if (state.lastScanAt > 0L) {
                "Last scan: ${Format.dateTime(state.lastScanAt)} · ${Format.groupIndian(state.lastScanMsgs.toLong())} messages checked · ${state.lastScanImported} payment${if (state.lastScanImported != 1) "s" else ""} added."
            } else {
                "Your SMS inbox hasn't been scanned yet. A scan reads bank alerts already on this phone and imports the payments it recognises. Safe to run again anytime — duplicates are skipped."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Spacer(Modifier.height(10.dp))

        if (state.scan.running) {
            SpendLensCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                contentPadding = PaddingValues(14.dp),
            ) {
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
                        Text(
                            text = "${Format.groupIndian(state.scan.scanned.toLong())} checked · ${Format.groupIndian(state.scan.imported.toLong())} payment${if (state.scan.imported == 1) "" else "s"} found so far",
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
        } else {
            Button(
                onClick = if (state.smsGranted) onScan else onRequestSms,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = if (state.smsGranted) Icons.Rounded.Refresh else Icons.Rounded.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(if (state.smsGranted) "Scan SMS inbox" else "Allow SMS access")
            }
        }

        // ------------------------------------------------------------ budget
        SectionLabel("Budget")
        SpendLensCard(
            modifier = Modifier.padding(horizontal = 20.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly budget",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (state.budgetPaise > 0L) "${Format.inr(state.budgetPaise)} per month · regular spending only"
                        else "Not set. Add one to see what is safe to spend each day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                    )
                }
                TextButton(onClick = onEditBudget) {
                    Text(if (state.budgetPaise > 0L) "Edit" else "Set")
                }
            }
        }

        // ------------------------------------------------------------ learned rules
        SectionLabel("Learned rules")
        Text(
            text = "Every confirm or change in the Review inbox saves a rule. Rules are checked before anything else and apply to new payments. Delete one to let SpendLens guess again for that merchant.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Spacer(Modifier.height(10.dp))
        if (state.rules.isEmpty()) {
            SpendLensCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = "No rules yet. Fix a category in the Review inbox and it will show up here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        } else {
            SpendLensCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                state.rules.forEachIndexed { index, rule ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryBubble(rule.movement, rule.category, size = 36.dp, emojiSize = 16.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = "Always → ${rule.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!rule.vpa.isNullOrBlank()) {
                                Text(
                                    text = "@${rule.vpa}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteRule(rule) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete rule for ${rule.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------ data
        SectionLabel("Your data")
        SpendLensCard(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Stored on this phone",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${state.txns.size} payment${if (state.txns.size != 1) "s" else ""} and ${state.rules.size} learned rule${if (state.rules.size != 1) "s" else ""} in SpendLens' private database. Nothing is backed up to a cloud.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onClearAll,
                enabled = state.txns.isNotEmpty() || state.rules.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(vertical = 11.dp),
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear all data")
            }
        }

        // ------------------------------------------------------------ good to know
        SectionLabel("Good to know")
        SpendLensCard(modifier = Modifier.padding(horizontal = 20.dp)) {
            TipRow(
                emoji = "💸",
                title = "Cash is invisible",
                body = "SpendLens only sees bank SMS and UPI notifications. Add cash payments by hand from Activity.",
            )
            Spacer(Modifier.height(12.dp))
            TipRow(
                emoji = "🏷️",
                title = "Not every payment is spending",
                body = "Money sent to friends, credit card bill payments and investments are tracked separately so your monthly number stays meaningful.",
            )
            Spacer(Modifier.height(12.dp))
            TipRow(
                emoji = "📩",
                title = "Some alerts may not match",
                body = "Banks word messages differently. If a payment is missing, check the original SMS has an amount and a debit or credit word, and that it came from a bank sender.",
            )
            Spacer(Modifier.height(12.dp))
            TipRow(
                emoji = "🔁",
                title = "Duplicates are skipped",
                body = "When both a bank SMS and a Google Pay / PhonePe notification describe the same payment, SpendLens keeps one record and uses the notification's cleaner merchant name.",
            )
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = "SpendLens 1.0 · On-device expense tracker",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 8.dp),
    )
}

@Composable
private fun StatusRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onClick: (() -> Unit)?,
) {
    val credit = creditColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(
            icon = icon,
            tint = if (granted) credit else MaterialTheme.colorScheme.onPrimaryContainer,
            bg = if (granted) credit.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Pill(text = actionLabel, bg = credit.copy(alpha = 0.14f), fg = credit)
        } else if (onClick != null) {
            Pill(
                text = actionLabel,
                bg = MaterialTheme.colorScheme.primary,
                fg = MaterialTheme.colorScheme.onPrimary,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun TipRow(emoji: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(text = emoji, fontSize = 17.sp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
            )
        }
    }
}
