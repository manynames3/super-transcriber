package com.supremeaiventures.supertranscriber

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AppColors {
    val ink = Color(0xFF0B0C12)
    val panel = Color(0xFF13151E)
    val panelSoft = Color(0xFF1B1D29)
    val panelRaised = Color(0xFF222432)
    val line = Color(0xFF3A3D4B)
    val text = Color(0xFFF5F0E9)
    val muted = Color(0xFFA5A2AE)
    val gold = Color(0xFFD4A843)
    val goldSoft = Color(0x332F2615)
    val green = Color(0xFF4FD39B)
    val red = Color(0xFFFF8B8B)
    val violet = Color(0xFFB1A0FF)
}

object AppTypography {
    val display = TextStyle(
        color = AppColors.text,
        fontFamily = FontFamily.Serif,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.2).sp,
    )
    val heading = TextStyle(
        color = AppColors.text,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    )
    val title = TextStyle(
        color = AppColors.text,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val body = TextStyle(
        color = AppColors.text,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )
    val small = TextStyle(
        color = AppColors.muted,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
    val eyebrow = TextStyle(
        color = AppColors.gold,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp,
    )
}

@Composable
fun AppPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(AppColors.panel.copy(alpha = 0.96f))
            .border(1.dp, AppColors.line.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
            .padding(20.dp),
    ) {
        content()
    }
}

@Composable
fun BrandHeader(
    email: String? = null,
    onBack: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.gold),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("∿", style = TextStyle(color = AppColors.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.width(10.dp))
            BasicText("Super Transcriber", style = AppTypography.title)
            Spacer(Modifier.width(5.dp))
            BasicText("AI", style = AppTypography.small.copy(fontSize = 11.sp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                HeaderAction("Back", onBack)
                Spacer(Modifier.width(8.dp))
            }
            if (!email.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AppColors.panelSoft)
                        .border(1.dp, AppColors.line, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    BasicText(email, style = AppTypography.small.copy(fontSize = 11.sp))
                }
                Spacer(Modifier.width(8.dp))
            }
            if (onSignOut != null) HeaderAction("Sign out", onSignOut)
        }
    }
}

@Composable
private fun HeaderAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        BasicText(label, style = AppTypography.small.copy(color = AppColors.gold))
    }
}

@Composable
fun Eyebrow(text: String) {
    BasicText(text.uppercase(), style = AppTypography.eyebrow)
}

@Composable
fun GoldButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (enabled) AppColors.gold else AppColors.panelRaised)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = AppTypography.body.copy(
                color = if (enabled) AppColors.ink else AppColors.muted,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

@Composable
fun OutlineButton(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.panelSoft)
            .border(1.dp, if (enabled) AppColors.line else AppColors.line.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = AppTypography.small.copy(color = if (enabled) AppColors.text else AppColors.muted))
    }
}

@Composable
fun LinkButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        BasicText(label, style = AppTypography.body.copy(color = AppColors.gold, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun LabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(label, style = AppTypography.small.copy(color = AppColors.text))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(AppColors.panelSoft)
                .border(1.dp, AppColors.line, RoundedCornerShape(13.dp))
                .padding(horizontal = 15.dp, vertical = 14.dp),
            singleLine = true,
            textStyle = AppTypography.body,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { innerTextField ->
                Box {
                    if (value.isBlank()) BasicText(placeholder, style = AppTypography.body.copy(color = AppColors.muted))
                    innerTextField()
                }
            },
        )
    }
}

@Composable
fun MessageBanner(message: String?, isError: Boolean) {
    if (message.isNullOrBlank()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (isError) AppColors.red.copy(alpha = 0.12f) else AppColors.goldSoft)
            .border(1.dp, if (isError) AppColors.red.copy(alpha = 0.5f) else AppColors.gold.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
            .padding(13.dp),
    ) {
        BasicText(message, style = AppTypography.small.copy(color = if (isError) AppColors.red else AppColors.gold))
    }
}

@Composable
fun StatusPill(status: JobStatus) {
    val (label, color) = when (status) {
        JobStatus.COMPLETED -> "Completed" to AppColors.green
        JobStatus.FAILED -> "Failed" to AppColors.red
        JobStatus.IN_PROGRESS -> "In progress" to AppColors.gold
        JobStatus.PENDING -> "Pending" to AppColors.gold
        JobStatus.UNKNOWN -> "Unknown" to AppColors.muted
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        BasicText(label, style = AppTypography.small.copy(color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun LoadingMark() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(50))
            .border(2.dp, AppColors.gold, RoundedCornerShape(50)),
    )
}

fun formatDuration(seconds: Int): String {
    val safeSeconds = seconds.coerceAtLeast(0)
    return "${safeSeconds / 60}:${(safeSeconds % 60).toString().padStart(2, '0')}"
}

fun formatFileSize(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}

fun estimatedCost(seconds: Int): String {
    return "$%.4f".format((seconds / 60.0) * 0.024)
}
