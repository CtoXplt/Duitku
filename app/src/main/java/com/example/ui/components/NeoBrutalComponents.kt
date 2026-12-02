package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack

/**
 * Core Neobrutalist card/surface primitive with crisp 2dp ink border and solid hard offset shadow.
 */
@Composable
fun NeoBrutalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DuitkuTheme.colors.surface,
    borderColor: Color = DuitkuTheme.colors.inkBorder,
    shadowColor: Color = DuitkuTheme.colors.inkShadow,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    fillWidth: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .drawBehind {
                    val shift = shadowOffset.toPx()
                    val r = cornerRadius.toPx()
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(shift, shift),
                        size = size,
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, borderColor, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Circular Neobrutalist icon button matching the reference top-bar circular buttons.
 */
@Composable
fun NeoBrutalCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = DuitkuTheme.colors.surface,
    iconTint: Color = DuitkuTheme.colors.onPastel,
    size: Dp = 46.dp,
    shadowOffset: Dp = 3.dp
) {
    val colors = DuitkuTheme.colors
    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .drawBehind {
                    val shift = shadowOffset.toPx()
                    drawCircle(
                        color = colors.inkShadow,
                        radius = this.size.minDimension / 2f,
                        center = Offset(center.x + shift, center.y + shift)
                    )
                }
                .clip(CircleShape)
                .background(containerColor)
                .border(2.dp, colors.inkBorder, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * Capsule pill chip/button with thick black border and optional hard offset shadow.
 */
@Composable
fun NeoBrutalPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = DuitkuTheme.colors.cardMint,
    unselectedColor: Color = DuitkuTheme.colors.surface,
    leadingIcon: ImageVector? = null,
    fillWidth: Boolean = false
) {
    val colors = DuitkuTheme.colors
    val bg = if (selected) selectedColor else unselectedColor
    val fg = if (bg.luminance() > 0.45f) InkBlack else DarkTextPrimary
    val shadowOffset = if (selected) 3.dp else 2.dp

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(minHeight = 42.dp)
                .drawBehind {
                    val shift = shadowOffset.toPx()
                    val r = size.height / 2f
                    drawRoundRect(
                        color = colors.inkShadow,
                        topLeft = Offset(shift, shift),
                        size = size,
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                .clip(CircleShape)
                .background(bg)
                .border(2.dp, colors.inkBorder, CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = if (fillWidth) 6.dp else 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Playful 4-point sparkle doodle from the reference Neobrutalism illustration.
 */
@Composable
fun SparkleDoodle(
    modifier: Modifier = Modifier,
    fillColor: Color = DuitkuTheme.colors.cardYellow,
    outlineColor: Color = DuitkuTheme.colors.inkBorder,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx, cy, w, cy)
            quadraticTo(cx, cy, cx, h)
            quadraticTo(cx, cy, 0f, cy)
            quadraticTo(cx, cy, cx, 0f)
            close()
        }
        drawPath(path = path, color = fillColor)
        drawPath(path = path, color = outlineColor, style = Stroke(width = 2.dp.toPx()))
    }
}
