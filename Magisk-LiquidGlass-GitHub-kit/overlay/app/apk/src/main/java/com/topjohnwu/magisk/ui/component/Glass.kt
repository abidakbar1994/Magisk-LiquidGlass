package com.topjohnwu.magisk.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Liquid Glass look.
 *
 * style 0 = "Glass": frosted, more opaque surfaces.
 * style 1 = "Extra glass": clearer surfaces, stronger rims and shine, brighter wallpaper.
 */
@Immutable
data class GlassSpec(
    val isDark: Boolean = false,
    val style: Int = 0,
    val accent: Color = Color(0xFF00AF9C),
    val accent2: Color = Color(0xFF5B8CFF),
) {
    val extra: Boolean get() = style == 1
}

val LocalGlass = staticCompositionLocalOf { GlassSpec() }

/** Extra bottom space so content can scroll above the floating tab bar. */
val LocalGlassBarPadding = compositionLocalOf { 0.dp }

private val GlassPink = Color(0xFFFF7AB6)
private val GlassOrange = Color(0xFFFFB347)

/** Scaffold insets for the main tab pages: system bars plus room for the floating tab bar. */
@Composable
fun glassContentInsets(): WindowInsets =
    ScaffoldDefaults.contentWindowInsets.add(WindowInsets(bottom = LocalGlassBarPadding.current))

/** Colourful blurred-looking wallpaper the glass sits on. */
fun Modifier.glassWallpaper(): Modifier = composed {
    val g = LocalGlass.current
    val strength = if (g.extra) 1f else 0.7f
    val blobAlpha = (if (g.isDark) 0.45f else 0.6f) * strength
    val base = if (g.isDark) {
        listOf(Color(0xFF06201D), Color(0xFF0E1433), Color(0xFF2A0C20))
    } else {
        listOf(Color(0xFFDDF7F1), Color(0xFFE3E8FF), Color(0xFFFFE6F1))
    }
    drawBehind {
        val w = size.width
        val h = size.height
        val r = max(w, h)
        drawRect(Brush.linearGradient(base, start = Offset.Zero, end = Offset(w, h)))
        fun blob(color: Color, cx: Float, cy: Float, radius: Float) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset(w * cx, h * cy),
                    radius = r * radius,
                )
            )
        }
        blob(g.accent.copy(alpha = blobAlpha), 0.1f, 0.08f, 0.55f)
        blob(g.accent2.copy(alpha = blobAlpha), 0.95f, 0.3f, 0.5f)
        blob(GlassPink.copy(alpha = blobAlpha * 0.8f), 0.3f, 0.88f, 0.6f)
        if (g.extra) {
            blob(GlassOrange.copy(alpha = blobAlpha * 0.7f), 0.2f, 0.55f, 0.35f)
            blob(g.accent.copy(alpha = blobAlpha * 0.8f), 0.85f, 0.72f, 0.4f)
        }
    }
}

/** Bright rim around a glass surface. */
@Composable
fun glassBorder(): BorderStroke {
    val g = LocalGlass.current
    val top = Color.White.copy(
        alpha = if (g.isDark) (if (g.extra) 0.5f else 0.28f) else (if (g.extra) 0.95f else 0.75f)
    )
    val mid = Color.White.copy(alpha = if (g.isDark) 0.05f else 0.18f)
    val tint = g.accent.copy(alpha = if (g.extra) 0.45f else 0.25f)
    val glint = GlassPink.copy(alpha = if (g.extra) 0.6f else 0.3f)
    return BorderStroke(
        width = if (g.extra) 1.5.dp else 1.dp,
        brush = Brush.linearGradient(listOf(top, mid, tint, mid, glint)),
    )
}

/** Top shine (and a lower glint for Extra glass) drawn behind the content of a glass surface. */
fun Modifier.glassSheen(shape: Shape): Modifier = composed {
    val g = LocalGlass.current
    val topAlpha = if (g.isDark) (if (g.extra) 0.16f else 0.08f) else (if (g.extra) 0.55f else 0.32f)
    val glintAlpha = if (g.isDark) 0.06f else 0.25f
    clip(shape).drawBehind {
        drawRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = topAlpha),
                0.45f to Color.Transparent,
                startY = 0f,
                endY = size.height,
            )
        )
        if (g.extra) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = glintAlpha), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 1.05f),
                    radius = max(size.width, size.height) * 0.5f,
                )
            )
        }
    }
}

/** Translucent fill + sheen + rim, for custom glass shapes (tab bar, buttons, badges). */
fun Modifier.glass(shape: Shape, strong: Boolean = false): Modifier = composed {
    val g = LocalGlass.current
    val fillAlpha = when {
        g.isDark && g.extra -> if (strong) 0.22f else 0.10f
        g.isDark -> if (strong) 0.30f else 0.18f
        g.extra -> if (strong) 0.40f else 0.18f
        else -> if (strong) 0.65f else 0.42f
    }
    val fill = if (g.isDark) Color.White.copy(alpha = fillAlpha * 0.5f) else Color.White.copy(alpha = fillAlpha)
    val border = glassBorder()
    this
        .glassSheen(shape)
        .background(fill, shape)
        .border(border, shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.glassSheen(shape),
        shape = shape,
        colors = colors,
        border = glassBorder(),
        content = content,
    )
}

@Composable
fun GlassCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier.glassSheen(shape),
        enabled = enabled,
        shape = shape,
        colors = colors,
        border = glassBorder(),
        content = content,
    )
}

/** Height reserved for the floating tab bar (bar + gap). */
val GlassBarHeight: Dp = 64.dp
val GlassBarGap: Dp = 12.dp
