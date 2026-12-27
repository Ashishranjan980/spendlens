package com.ashishranjan.spendlens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.ui.theme.ExtraColors
import com.ashishranjan.spendlens.ui.theme.creditColor

@Composable
fun OnboardingScreen(
    smsGranted: Boolean,
    notifGranted: Boolean,
    onAllowSms: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        // ------------------------------------------------------------ hero
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(ExtraColors.HeroStart, ExtraColors.HeroMid, ExtraColors.HeroEnd)
                    )
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 46.dp, y = (-54).dp)
                    .size(170.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-40).dp, y = 60.dp)
                    .size(130.dp)
                    .clip(CircleShape)
                    .background(ExtraColors.HeroAmber.copy(alpha = 0.10f)),
            )
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ExtraColors.HeroAmber),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "₹",
                            color = ExtraColors.HeroStart,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "SpendLens",
                        style = MaterialTheme.typography.titleMedium,
                        color = ExtraColors.HeroText,
                        letterSpacing = 0.4.sp,
                    )
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = "Know where\nyour money goes.",
                    color = ExtraColors.HeroText,
                    fontSize = 33.sp,
                    lineHeight = 39.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "SpendLens reads your bank SMS alerts and UPI app notifications, then sorts every payment — right here on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExtraColors.HeroMuted,
                    lineHeight = 21.sp,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip("No internet")
                    HeroChip("No bank login")
                    HeroChip("No cloud")
                }
            }
        }

        // ------------------------------------------------------------ how it works
        Column(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            StepRow(
                number = "1",
                title = "Capture automatically",
                body = "Bank SMS alerts are caught the moment they arrive. Google Pay, PhonePe and Paytm notifications add clean merchant names.",
            )
            StepRow(
                number = "2",
                title = "Sort without lifting a finger",
                body = "Rent, Swiggy, Blinkit, Zerodha, electricity bills… known names are filed instantly. Anything unsure waits in your review inbox for one tap.",
            )
            StepRow(
                number = "3",
                title = "See the real monthly number",
                body = "One-time setup costs, transfers and investments stay separate, so you can see what is actually driving your monthly spending.",
            )
        }

        // ------------------------------------------------------------ privacy
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 22.dp)
                .fillMaxWidth(),
            shape = CardShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircle(
                    icon = Icons.Rounded.Lock,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    bg = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Private by design",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "SpendLens has no INTERNET permission, so nothing can ever leave this phone. No account, no ads, no cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        lineHeight = 17.sp,
                    )
                }
            }
        }

        // ------------------------------------------------------------ permissions
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Turn on automatic capture",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Optional — you can allow these now or later in Settings. Cash payments can always be added by hand.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(12.dp))
            PermissionRow(
                icon = Icons.Rounded.Sms,
                title = "Bank SMS access",
                description = if (smsGranted) "Allowed. Bank alerts will be captured as they arrive."
                else "Needed for real-time capture and the one-time inbox scan.",
                granted = smsGranted,
                actionLabel = if (smsGranted) "Allowed" else "Allow",
                onClick = onAllowSms,
            )
            Spacer(Modifier.height(10.dp))
            PermissionRow(
                icon = Icons.Rounded.Notifications,
                title = "Notification access",
                description = if (notifGranted) "Allowed. Payment notifications will sharpen merchant names."
                else "Reads payment confirmations from Google Pay, PhonePe & Paytm.",
                granted = notifGranted,
                actionLabel = if (notifGranted) "Allowed" else "Open settings",
                onClick = onOpenNotifSettings,
            )
        }

        // ------------------------------------------------------------ CTA
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = "Start using SpendLens",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "You can start with nothing granted and add payments manually.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.11f),
        shadowElevation = 0.dp,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = ExtraColors.HeroText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun StepRow(number: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val credit = creditColor()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (!granted) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircle(
                icon = if (granted) Icons.Rounded.Check else icon,
                tint = if (granted) credit else MaterialTheme.colorScheme.primary,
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
                Pill(
                    text = "On",
                    bg = credit.copy(alpha = 0.14f),
                    fg = credit,
                )
            } else {
                Pill(
                    text = actionLabel,
                    bg = MaterialTheme.colorScheme.primary,
                    fg = MaterialTheme.colorScheme.onPrimary,
                    onClick = onClick,
                )
            }
        }
    }
}
