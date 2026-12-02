package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuitkuTheme
import kotlin.math.roundToInt

@Composable
fun PinLockScreen(
    errorText: String?,
    onVerifyPin: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    val haptics = LocalHapticFeedback.current
    var pin by remember { mutableStateOf("") }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorText) {
        if (errorText != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            pin = ""
            for (delta in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                shakeOffset.animateTo(delta, tween(45))
            }
        }
    }

    fun appendDigit(d: String) {
        if (pin.length >= 4) return
        onClearError()
        val updated = pin + d
        pin = updated
        if (updated.length == 4) {
            onVerifyPin(updated)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.cardLavender)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colors.cardYellow)
                    .border(2.5.dp, colors.inkBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Kunci Aplikasi",
                    tint = colors.onPastel,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Duitku Terkunci",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onPastel,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Masukkan PIN 4 digit untuk membuka catatan keuangan Anda",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPastel.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val filled = idx < pin.length
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (filled) colors.cardMint else Color.White)
                            .border(2.dp, colors.inkBorder, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = errorText ?: " ",
                style = MaterialTheme.typography.bodySmall,
                color = colors.expense,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(24.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(modifier = Modifier.size(72.dp))
                                "DEL" -> Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .drawBehind {
                                            val s = 3.dp.toPx()
                                            drawCircle(
                                                color = colors.inkShadow,
                                                radius = size.minDimension / 2f,
                                                center = Offset(center.x + s, center.y + s)
                                            )
                                        }
                                        .clip(CircleShape)
                                        .background(colors.cardCoral)
                                        .border(2.dp, colors.inkBorder, CircleShape)
                                        .clickable {
                                            if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        }
                                        .testTag("pin_backspace"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Hapus digit",
                                        tint = colors.onPastel
                                    )
                                }
                                else -> Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .drawBehind {
                                            val s = 3.dp.toPx()
                                            drawCircle(
                                                color = colors.inkShadow,
                                                radius = size.minDimension / 2f,
                                                center = Offset(center.x + s, center.y + s)
                                            )
                                        }
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(2.dp, colors.inkBorder, CircleShape)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            appendDigit(key)
                                        }
                                        .testTag("pin_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = colors.onPastel,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
