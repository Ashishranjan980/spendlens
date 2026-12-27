package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.engine.Format
import com.ashishranjan.spendlens.model.CategoryOption
import com.ashishranjan.spendlens.model.Direction
import com.ashishranjan.spendlens.model.Movement
import com.ashishranjan.spendlens.model.Txn
import com.ashishranjan.spendlens.model.TxnSource
import com.ashishranjan.spendlens.ui.theme.categoryStyle
import com.ashishranjan.spendlens.ui.theme.creditColor
import com.ashishranjan.spendlens.ui.theme.warningColor

val CardShape = RoundedCornerShape(22.dp)
val HeroShape = RoundedCornerShape(28.dp)

/** The base card used across the app: soft surface, hairline border, generous corners. */
@Composable
fun SpendLensCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = CardShape
    Surface(
        modifier = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier,
        shape = shape,
        color = color,
        border = border,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun CategoryBubble(
    movement: Movement,
    category: String,
    size: Dp = 42.dp,
    emojiSize: TextUnit = 19.sp,
    modifier: Modifier = Modifier,
) {
    val style = categoryStyle(movement, category)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(percent = 32))
            .background(style.bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = style.emoji, fontSize = emojiSize, maxLines = 1)
    }
}

@Composable
fun IconCircle(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun Pill(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier,
        shape = shape,
        color = bg,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (emoji != null) {
                Text(text = emoji, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
        }
    }
}

/** Pastel category tag, e.g. "🍽️ Food & Dining". */
@Composable
fun CategoryTag(
    movement: Movement,
    category: String,
    modifier: Modifier = Modifier,
) {
    val style = categoryStyle(movement, category)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = style.bg,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = style.emoji, fontSize = 12.sp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = category,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 8.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

/** Tappable pill used for categories and quick actions. */
@Composable
fun PickerChip(
    label: String,
    emoji: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) {
            Text(text = emoji, fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryGrid(
    options: List<CategoryOption>,
    selected: CategoryOption?,
    onSelect: (CategoryOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = selected != null &&
                selected.movement == option.movement && selected.category == option.category
            PickerChip(
                label = option.label,
                emoji = option.emoji,
                selected = isSelected,
                onClick = { onSelect(option) },
            )
        }
    }
}

/** Small one-tap alternative chip (used in the inbox). */
@Composable
fun AltChip(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = emoji, fontSize = 12.sp)
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
fun EmptyState(
    emoji: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = emoji, fontSize = 44.sp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

// ---------------------------------------------------------------- txn helpers

fun viaLabel(txn: Txn): String = txn.via?.takeIf { it.isNotBlank() } ?: when (txn.source) {
    TxnSource.SMS -> "Bank SMS"
    TxnSource.NOTIF -> "Notification"
    TxnSource.MANUAL -> "Manual"
}

fun sourceLabel(txn: Txn): String = when (txn.source) {
    TxnSource.SMS -> "Bank SMS"
    TxnSource.NOTIF -> "Payment notification"
    TxnSource.MANUAL -> "Added manually"
}

fun signedAmount(txn: Txn): String =
    if (txn.direction == Direction.CREDIT) "+${Format.inr(txn.amountPaise)}" else "−${Format.inr(txn.amountPaise)}"

/** One-line, plain-language explanation of how a movement is treated in the monthly numbers. */
fun movementNote(movement: Movement): String = when (movement) {
    Movement.EXPENSE -> "Counts as monthly spending."
    Movement.ONE_TIME -> "One-time cost — kept out of your monthly spend."
    Movement.TRANSFER -> "Transfer — not counted as spending."
    Movement.INVESTMENT -> "Investment — not counted as spending."
    Movement.INCOME -> "Money in — not counted as spending."
    Movement.REFUND -> "Refund — shown separately from spending."
}

/** Standard transaction row used in Activity lists. */
@Composable
fun TxnRow(
    txn: Txn,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val credit = creditColor()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBubble(txn.movement, txn.category, size = 40.dp, emojiSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = txn.counterparty,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (txn.needsReview) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(warningColor()),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = "${Format.time(txn.ts)} · ${viaLabel(txn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = signedAmount(txn),
                style = MaterialTheme.typography.titleSmall,
                color = if (txn.direction == Direction.CREDIT) credit else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = txn.category,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
