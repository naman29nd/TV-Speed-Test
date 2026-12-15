package com.clayspeed.tv.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.clayspeed.tv.ui.theme.ClayPalette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private data class ClayPieceTone(
    val topArgb: Int,
    val midArgb: Int,
    val botArgb: Int,
    val shadowArgb: Int = 0x5E786B55,
    val innerLightArgb: Int = 0xCCFFFDF6.toInt(),
    val innerDarkArgb: Int = 0x70584E3B
) {
    companion object {
        fun fromTint(color: Color): ClayPieceTone {
            val top = lerpColor(color, ClayPalette.LightHighlight, 0.24f).toArgb()
            val mid = color.toArgb()
            val bot = lerpColor(color, Color(0xFF2B331F), 0.22f).toArgb()
            return ClayPieceTone(
                topArgb = top,
                midArgb = mid,
                botArgb = bot,
                shadowArgb = 0x62736650,
                innerLightArgb = lerpColor(color, ClayPalette.LightHighlight, 0.72f).copy(alpha = 0.72f).toArgb(),
                innerDarkArgb = lerpColor(color, Color(0xFF1F2516), 0.45f).copy(alpha = 0.55f).toArgb()
            )
        }

        val Ivory = ClayPieceTone(
            topArgb = 0xFFFFFDF8.toInt(),
            midArgb = 0xFFF7F0E2.toInt(),
            botArgb = 0xFFE3D7C2.toInt(),
            shadowArgb = 0x563A4628,
            innerLightArgb = 0xF0FFFFFF.toInt(),
            innerDarkArgb = 0x7AB0A084.toInt()
        )

        val WarmCream = ClayPieceTone(
            topArgb = 0xFFFCF6EA.toInt(),
            midArgb = 0xFFF0E6D3.toInt(),
            botArgb = 0xFFDDD0B8.toInt(),
            shadowArgb = 0x5A3F4B2D,
            innerLightArgb = 0xE6FFFDF8.toInt(),
            innerDarkArgb = 0x7EA49478.toInt()
        )

        val SoftSage = ClayPieceTone(
            topArgb = 0xFFB4BF9B.toInt(),
            midArgb = 0xFF98A67D.toInt(),
            botArgb = 0xFF7D8B63.toInt(),
            shadowArgb = 0x627B6E57,
            innerLightArgb = 0xB8E0E9CE.toInt(),
            innerDarkArgb = 0x8244512F.toInt()
        )

        val Sage = ClayPieceTone(
            topArgb = 0xFF9CA980.toInt(),
            midArgb = 0xFF849267.toInt(),
            botArgb = 0xFF6B7950.toInt(),
            shadowArgb = 0x6670634D,
            innerLightArgb = 0xAAE0E9CF.toInt(),
            innerDarkArgb = 0x883A4727.toInt()
        )

        val Olive = ClayPieceTone(
            topArgb = 0xFF6A7A50.toInt(),
            midArgb = 0xFF52613C.toInt(),
            botArgb = 0xFF3C492A.toInt(),
            shadowArgb = 0x686A5D47,
            innerLightArgb = 0x8AA6B68B.toInt(),
            innerDarkArgb = 0x99202815.toInt()
        )

        val RecessedCream = ClayPieceTone(
            topArgb = 0xFFD9CEB9.toInt(),
            midArgb = 0xFFE5DBC8.toInt(),
            botArgb = 0xFFEDE4D4.toInt(),
            shadowArgb = 0x4570634D,
            innerLightArgb = 0xCCFFFDF6.toInt(),
            innerDarkArgb = 0x889C8E74.toInt()
        )

        val Terracotta = ClayPieceTone(
            topArgb = 0xFFD28172.toInt(),
            midArgb = 0xFFB86556.toInt(),
            botArgb = 0xFF984B3D.toInt(),
            shadowArgb = 0x646E4E45,
            innerLightArgb = 0x99F7C5BB.toInt(),
            innerDarkArgb = 0x8E5D2318.toInt()
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped
    )
}

@Composable
private fun SculptedClayIconCanvas(
    cacheKey: Any,
    modifier: Modifier,
    drawSculpted: AndroidCanvas.(u: Float, ox: Float, oy: Float) -> Unit
) {
    val drawModifier = remember(cacheKey) {
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val u = size.minDimension
                if (u <= 1f) return@drawWithCache onDrawBehind {}

                val pad = ceil(u * 0.14f).toInt().coerceAtLeast(2)
                val bmpW = (ceil(size.width).toInt() + pad * 2).coerceAtLeast(4)
                val bmpH = (ceil(size.height).toInt() + pad * 2).coerceAtLeast(4)

                val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                val canvas = AndroidCanvas(bitmap)
                canvas.drawSculpted(u, pad.toFloat(), pad.toFloat())

                val img = bitmap.asImageBitmap()
                onDrawBehind {
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(-pad, -pad),
                        dstSize = IntSize(bmpW, bmpH)
                    )
                }
            }
    }
    Box(modifier = modifier) {
        Spacer(modifier = drawModifier)
    }
}

private fun AndroidCanvas.drawClayCircle(
    cx: Float,
    cy: Float,
    radius: Float,
    tone: ClayPieceTone,
    shadowScale: Float = 1f
) {
    if (shadowScale > 0f) {
        val shadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = tone.shadowArgb
            maskFilter = BlurMaskFilter((radius * 0.28f * shadowScale).coerceAtLeast(0.8f), BlurMaskFilter.Blur.NORMAL)
        }
        drawCircle(cx + radius * 0.10f * shadowScale, cy + radius * 0.16f * shadowScale, radius * 1.01f, shadow)
    }

    val fill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx - radius * 0.30f,
            cy - radius * 0.32f,
            radius * 1.45f,
            intArrayOf(tone.topArgb, tone.midArgb, tone.botArgb),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    drawCircle(cx, cy, radius, fill)

    val path = AndroidPath().apply { addCircle(cx, cy, radius, AndroidPath.Direction.CW) }
    save()
    clipPath(path)
    val rimW = (radius * 0.36f).coerceAtLeast(1.5f)
    val blur = (radius * 0.18f).coerceAtLeast(0.8f)

    val lightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = rimW
        color = tone.innerLightArgb
        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }
    drawCircle(cx + radius * 0.12f, cy + radius * 0.14f, radius + rimW * 0.36f, lightPaint)

    val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = rimW
        color = tone.innerDarkArgb
        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }
    drawCircle(cx - radius * 0.12f, cy - radius * 0.15f, radius + rimW * 0.36f, darkPaint)
    restore()
}

private fun AndroidCanvas.drawClayRoundRect(
    rect: RectF,
    cornerRadius: Float,
    tone: ClayPieceTone,
    shadowOffset: Float,
    shadowBlur: Float,
    recessed: Boolean = false
) {
    val path = AndroidPath().apply {
        addRoundRect(rect, cornerRadius, cornerRadius, AndroidPath.Direction.CW)
    }

    if (!recessed && shadowOffset > 0f) {
        val shadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = tone.shadowArgb
            maskFilter = BlurMaskFilter(shadowBlur.coerceAtLeast(0.8f), BlurMaskFilter.Blur.NORMAL)
        }
        save()
        translate(shadowOffset * 0.65f, shadowOffset)
        drawPath(path, shadow)
        restore()
    }

    val fill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            rect.left,
            rect.top,
            rect.right,
            rect.bottom,
            intArrayOf(tone.topArgb, tone.midArgb, tone.botArgb),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    drawPath(path, fill)

    save()
    clipPath(path)
    val minSide = minOf(rect.width(), rect.height())
    val rimW = (minSide * 0.28f).coerceAtLeast(1.4f)
    val halfRim = rimW * 0.5f
    val blur = (minSide * 0.12f).coerceAtLeast(0.8f)
    val shift = minSide * 0.12f

    if (!recessed) {
        val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = rimW
            color = tone.innerDarkArgb
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        drawRoundRect(
            RectF(rect.left - halfRim - shift, rect.top - halfRim - shift, rect.right + halfRim - shift, rect.bottom + halfRim - shift),
            cornerRadius + halfRim,
            cornerRadius + halfRim,
            darkPaint
        )

        val lightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = rimW * 0.85f
            color = tone.innerLightArgb
            maskFilter = BlurMaskFilter((blur * 0.85f).coerceAtLeast(0.7f), BlurMaskFilter.Blur.NORMAL)
        }
        drawRoundRect(
            RectF(rect.left - halfRim + shift, rect.top - halfRim + shift, rect.right + halfRim + shift, rect.bottom + halfRim + shift),
            cornerRadius + halfRim,
            cornerRadius + halfRim,
            lightPaint
        )
    } else {
        val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = rimW
            color = tone.innerDarkArgb
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        drawRoundRect(
            RectF(rect.left - halfRim + shift, rect.top - halfRim + shift, rect.right + halfRim + shift, rect.bottom + halfRim + shift),
            cornerRadius + halfRim,
            cornerRadius + halfRim,
            darkPaint
        )

        val lightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = rimW * 0.8f
            color = tone.innerLightArgb
            maskFilter = BlurMaskFilter((blur * 0.85f).coerceAtLeast(0.7f), BlurMaskFilter.Blur.NORMAL)
        }
        drawRoundRect(
            RectF(rect.left - halfRim - shift, rect.top - halfRim - shift, rect.right + halfRim - shift, rect.bottom + halfRim - shift),
            cornerRadius + halfRim,
            cornerRadius + halfRim,
            lightPaint
        )
    }
    restore()
}

private fun AndroidCanvas.drawClayShapePath(
    path: AndroidPath,
    bounds: RectF,
    tone: ClayPieceTone,
    shadowOffset: Float,
    shadowBlur: Float
) {
    if (shadowOffset > 0f) {
        val shadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = tone.shadowArgb
            maskFilter = BlurMaskFilter(shadowBlur.coerceAtLeast(0.8f), BlurMaskFilter.Blur.NORMAL)
        }
        save()
        translate(shadowOffset * 0.65f, shadowOffset)
        drawPath(path, shadow)
        restore()
    }

    val fill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
        shader = LinearGradient(
            bounds.left,
            bounds.top,
            bounds.right,
            bounds.bottom,
            intArrayOf(tone.topArgb, tone.midArgb, tone.botArgb),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    drawPath(path, fill)

    // Clipped internal highlight & underside bevel along path perimeter
    save()
    clipPath(path)
    val dim = minOf(bounds.width(), bounds.height())
    val strokeW = (dim * 0.22f).coerceAtLeast(1.4f)
    val blur = (dim * 0.11f).coerceAtLeast(0.7f)
    val shift = dim * 0.08f

    val darkEdge = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = strokeW
        strokeJoin = AndroidPaint.Join.ROUND
        color = tone.innerDarkArgb
        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }
    save()
    translate(-shift, -shift)
    drawPath(path, darkEdge)
    restore()

    val lightEdge = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = strokeW * 0.85f
        strokeJoin = AndroidPaint.Join.ROUND
        color = tone.innerLightArgb
        maskFilter = BlurMaskFilter((blur * 0.85f).coerceAtLeast(0.7f), BlurMaskFilter.Blur.NORMAL)
    }
    save()
    translate(shift, shift)
    drawPath(path, lightEdge)
    restore()

    restore()
}

private fun AndroidCanvas.drawClayTubeStroke(
    path: AndroidPath,
    bounds: RectF,
    strokeWidth: Float,
    tone: ClayPieceTone,
    shadowOffset: Float
) {
    // Soft shadow under extruded coil
    if (shadowOffset > 0f) {
        val shadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
            color = tone.shadowArgb
            maskFilter = BlurMaskFilter((shadowOffset * 1.15f).coerceAtLeast(0.8f), BlurMaskFilter.Blur.NORMAL)
        }
        save()
        translate(shadowOffset * 0.6f, shadowOffset)
        drawPath(path, shadow)
        restore()
    }

    // Underside shade of thick tube
    val darkUnder = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        color = tone.botArgb
    }
    save()
    translate(strokeWidth * 0.07f, strokeWidth * 0.10f)
    drawPath(path, darkUnder)
    restore()

    // Main sculpted dome stroke
    val mainPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        this.strokeWidth = strokeWidth * 0.96f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        shader = LinearGradient(
            bounds.left,
            bounds.top,
            bounds.right,
            bounds.bottom,
            intArrayOf(tone.topArgb, tone.midArgb, tone.botArgb),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    drawPath(path, mainPaint)

    // Upper-left catchlight sheen ridge along extruded coil
    val highlightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        this.strokeWidth = (strokeWidth * 0.28f).coerceAtLeast(1f)
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        color = tone.innerLightArgb
    }
    save()
    translate(-strokeWidth * 0.12f, -strokeWidth * 0.14f)
    drawPath(path, highlightPaint)
    restore()
}

@Composable
fun ClayWifiIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    val tone = remember(tint) {
        when (tint) {
            ClayPalette.DeepOlive -> ClayPieceTone.Olive
            ClayPalette.PrimarySage -> ClayPieceTone.Sage
            ClayPalette.ErrorClay -> ClayPieceTone.Terracotta
            ClayPalette.ButtonText, ClayPalette.LightHighlight -> ClayPieceTone.Ivory
            else -> ClayPieceTone.fromTint(tint)
        }
    }
    SculptedClayIconCanvas(cacheKey = "wifi_${tint.value}", modifier = modifier) { u, ox, oy ->
        val cx = ox + u * 0.50f
        val cy = oy + u * 0.78f
        val strokeW = u * 0.125f
        val shadow = u * 0.045f

        val outerR = u * 0.44f
        val outerPath = AndroidPath().apply {
            addArc(RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR), 224f, 92f)
        }
        drawClayTubeStroke(
            path = outerPath,
            bounds = RectF(cx - outerR, cy - outerR, cx + outerR, cy),
            strokeWidth = strokeW,
            tone = tone,
            shadowOffset = shadow
        )

        val midR = u * 0.27f
        val midPath = AndroidPath().apply {
            addArc(RectF(cx - midR, cy - midR, cx + midR, cy + midR), 224f, 92f)
        }
        drawClayTubeStroke(
            path = midPath,
            bounds = RectF(cx - midR, cy - midR, cx + midR, cy),
            strokeWidth = strokeW,
            tone = tone,
            shadowOffset = shadow
        )

        drawClayCircle(cx = cx, cy = cy, radius = u * 0.095f, tone = tone, shadowScale = 1f)
    }
}

@Composable
fun ClayHomeIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val isLight = tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight
    SculptedClayIconCanvas(cacheKey = "home_$isLight", modifier = modifier) { u, ox, oy ->
        val wallTone = if (isLight) ClayPieceTone.WarmCream else ClayPieceTone.SoftSage
        val roofTone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.Olive
        val doorTone = if (isLight) ClayPieceTone.Sage else ClayPieceTone.Ivory

        // Layer 1: Rounded clay house block
        val wallRect = RectF(ox + u * 0.21f, oy + u * 0.40f, ox + u * 0.79f, oy + u * 0.86f)
        drawClayRoundRect(
            rect = wallRect,
            cornerRadius = u * 0.11f,
            tone = wallTone,
            shadowOffset = u * 0.055f,
            shadowBlur = u * 0.06f
        )

        // Layer 2: Thick sculpted pitched roof cap layered over the wall
        val roofPath = AndroidPath().apply {
            moveTo(ox + u * 0.50f, oy + u * 0.13f)
            lineTo(ox + u * 0.88f, oy + u * 0.45f)
            quadTo(ox + u * 0.90f, oy + u * 0.53f, ox + u * 0.81f, oy + u * 0.53f)
            lineTo(ox + u * 0.50f, oy + u * 0.29f)
            lineTo(ox + u * 0.19f, oy + u * 0.53f)
            quadTo(ox + u * 0.10f, oy + u * 0.53f, ox + u * 0.12f, oy + u * 0.45f)
            close()
        }
        val roofBounds = RectF(ox + u * 0.11f, oy + u * 0.13f, ox + u * 0.89f, oy + u * 0.53f)
        drawClayShapePath(
            path = roofPath,
            bounds = roofBounds,
            tone = roofTone,
            shadowOffset = u * 0.05f,
            shadowBlur = u * 0.055f
        )

        // Layer 3: Sculpted doorway pill sitting proudly inside house front
        val doorRect = RectF(ox + u * 0.41f, oy + u * 0.57f, ox + u * 0.59f, oy + u * 0.84f)
        drawClayRoundRect(
            rect = doorRect,
            cornerRadius = u * 0.08f,
            tone = doorTone,
            shadowOffset = u * 0.03f,
            shadowBlur = u * 0.035f
        )
    }
}

@Composable
fun ClayAnalyticsIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val isLight = tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight
    SculptedClayIconCanvas(cacheKey = "analytics_$isLight", modifier = modifier) { u, ox, oy ->
        val trayTone = if (isLight) ClayPieceTone.WarmCream else ClayPieceTone.Olive
        val bar1Tone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.SoftSage
        val bar2Tone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.Sage
        val bar3Tone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.Olive

        val shelfBottom = oy + u * 0.86f
        val barBottom = oy + u * 0.77f
        val barW = u * 0.175f
        val barCorner = barW * 0.45f

        // Layer 2: Three staggered plump 3D clay bars standing behind/on shelf
        drawClayRoundRect(
            rect = RectF(ox + u * 0.16f, oy + u * 0.48f, ox + u * 0.16f + barW, barBottom),
            cornerRadius = barCorner,
            tone = bar1Tone,
            shadowOffset = u * 0.045f,
            shadowBlur = u * 0.05f
        )
        drawClayRoundRect(
            rect = RectF(ox + u * 0.412f, oy + u * 0.18f, ox + u * 0.412f + barW, barBottom),
            cornerRadius = barCorner,
            tone = bar2Tone,
            shadowOffset = u * 0.05f,
            shadowBlur = u * 0.055f
        )
        drawClayRoundRect(
            rect = RectF(ox + u * 0.665f, oy + u * 0.31f, ox + u * 0.665f + barW, barBottom),
            cornerRadius = barCorner,
            tone = bar3Tone,
            shadowOffset = u * 0.05f,
            shadowBlur = u * 0.055f
        )

        // Layer 1: Sculpted clay base tray bar anchoring the 3 pillars
        drawClayRoundRect(
            rect = RectF(ox + u * 0.10f, barBottom - u * 0.03f, ox + u * 0.90f, shelfBottom),
            cornerRadius = u * 0.06f,
            tone = trayTone,
            shadowOffset = u * 0.045f,
            shadowBlur = u * 0.05f
        )
    }
}

@Composable
fun ClayHistoryIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val isLight = tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight
    SculptedClayIconCanvas(cacheKey = "history_$isLight", modifier = modifier) { u, ox, oy ->
        val outerTone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.Sage
        val dialTone = if (isLight) ClayPieceTone.WarmCream else ClayPieceTone.Ivory
        val handTone = if (isLight) ClayPieceTone.Olive else ClayPieceTone.Olive

        val cx = ox + u * 0.50f
        val cy = oy + u * 0.50f

        // Layer 1: Thick sculpted circular clock body
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.40f, tone = outerTone, shadowScale = 1.05f)

        // Layer 2: Softly nested inner circular clock dial
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.275f, tone = dialTone, shadowScale = 0.45f)

        // Layer 3: Sculpted 3D clock hands + center spherical pin
        val handsPath = AndroidPath().apply {
            moveTo(cx, oy + u * 0.32f)
            lineTo(cx, cy)
            lineTo(ox + u * 0.64f, oy + u * 0.58f)
        }
        drawClayTubeStroke(
            path = handsPath,
            bounds = RectF(cx - u * 0.06f, oy + u * 0.31f, ox + u * 0.65f, oy + u * 0.59f),
            strokeWidth = u * 0.088f,
            tone = handTone,
            shadowOffset = u * 0.032f
        )
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.058f, tone = handTone, shadowScale = 0.6f)
    }
}

@Composable
fun ClayInfoIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val isLight = tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight
    SculptedClayIconCanvas(cacheKey = "info_$isLight", modifier = modifier) { u, ox, oy ->
        val outerTone = if (isLight) ClayPieceTone.Ivory else ClayPieceTone.Sage
        val innerTone = if (isLight) ClayPieceTone.WarmCream else ClayPieceTone.Ivory
        val glyphTone = ClayPieceTone.Olive

        val cx = ox + u * 0.50f
        val cy = oy + u * 0.50f

        // Layer 1: Plump circular clay medallion
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.40f, tone = outerTone, shadowScale = 1.05f)

        // Layer 2: Soft inner face medallion
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.285f, tone = innerTone, shadowScale = 0.45f)

        // Layer 3: Plump 3D sphere dot + pill stem for 'i'
        drawClayCircle(cx = cx, cy = oy + u * 0.345f, radius = u * 0.062f, tone = glyphTone, shadowScale = 0.75f)
        drawClayRoundRect(
            rect = RectF(cx - u * 0.058f, oy + u * 0.455f, cx + u * 0.058f, oy + u * 0.695f),
            cornerRadius = u * 0.058f,
            tone = glyphTone,
            shadowOffset = u * 0.032f,
            shadowBlur = u * 0.035f
        )
    }
}

@Composable
fun ClaySettingsIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "settings_${tint.value}", modifier = modifier) { u, ox, oy ->
        val gearTone = if (tint == ClayPalette.DeepOlive) ClayPieceTone.Olive else ClayPieceTone.Sage
        val hubTone = ClayPieceTone.Ivory
        val cx = ox + u * 0.50f
        val cy = oy + u * 0.50f

        // Continuous smooth 8-tooth sculpted clay cogwheel curve
        val path = AndroidPath()
        val samples = 64
        val baseR = u * 0.335f
        val ampR = u * 0.088f
        for (i in 0..samples) {
            val theta = (i.toDouble() / samples.toDouble()) * 2.0 * PI
            val wave = cos(theta * 8.0)
            // Soft plateau rounding so teeth look plump and molded like clay
            val shaped = kotlin.math.tanh(wave * 1.45)
            val r = (baseR + ampR * shaped.toFloat())
            val x = cx + (r * cos(theta)).toFloat()
            val y = cy + (r * sin(theta)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val bounds = RectF(cx - baseR - ampR, cy - baseR - ampR, cx + baseR + ampR, cy + baseR + ampR)
        drawClayShapePath(
            path = path,
            bounds = bounds,
            tone = gearTone,
            shadowOffset = u * 0.052f,
            shadowBlur = u * 0.055f
        )

        // Layer 2: Softly recessed/contrasting circular center hub
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.165f, tone = hubTone, shadowScale = 0.55f)
        // Layer 3: Subtle center axle dimple dot
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.072f, tone = ClayPieceTone.RecessedCream, shadowScale = 0f)
    }
}

@Composable
fun ClayPingIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "ping_${tint.value}", modifier = modifier) { u, ox, oy ->
        val cx = ox + u * 0.50f
        val cy = oy + u * 0.50f
        val outerTone = ClayPieceTone.SoftSage
        val innerTone = ClayPieceTone.Sage
        val coreTone = ClayPieceTone.Olive
        val strokeW = u * 0.095f
        val shadow = u * 0.038f

        val rOuter = u * 0.38f
        val leftOuter = AndroidPath().apply { addArc(RectF(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter), 135f, 90f) }
        val rightOuter = AndroidPath().apply { addArc(RectF(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter), -45f, 90f) }
        drawClayTubeStroke(leftOuter, RectF(cx - rOuter, cy - rOuter, cx, cy + rOuter), strokeW, outerTone, shadow)
        drawClayTubeStroke(rightOuter, RectF(cx, cy - rOuter, cx + rOuter, cy + rOuter), strokeW, outerTone, shadow)

        val rInner = u * 0.235f
        val leftInner = AndroidPath().apply { addArc(RectF(cx - rInner, cy - rInner, cx + rInner, cy + rInner), 135f, 90f) }
        val rightInner = AndroidPath().apply { addArc(RectF(cx - rInner, cy - rInner, cx + rInner, cy + rInner), -45f, 90f) }
        drawClayTubeStroke(leftInner, RectF(cx - rInner, cy - rInner, cx, cy + rInner), strokeW, innerTone, shadow)
        drawClayTubeStroke(rightInner, RectF(cx, cy - rInner, cx + rInner, cy + rInner), strokeW, innerTone, shadow)

        drawClayCircle(cx = cx, cy = cy, radius = u * 0.11f, tone = coreTone, shadowScale = 0.9f)
    }
}

@Composable
fun ClayJitterIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "jitter_${tint.value}", modifier = modifier) { u, ox, oy ->
        val path = AndroidPath().apply {
            moveTo(ox + u * 0.10f, oy + u * 0.52f)
            lineTo(ox + u * 0.28f, oy + u * 0.52f)
            lineTo(ox + u * 0.40f, oy + u * 0.20f)
            lineTo(ox + u * 0.55f, oy + u * 0.80f)
            lineTo(ox + u * 0.69f, oy + u * 0.36f)
            lineTo(ox + u * 0.77f, oy + u * 0.52f)
            lineTo(ox + u * 0.90f, oy + u * 0.52f)
        }
        drawClayTubeStroke(
            path = path,
            bounds = RectF(ox + u * 0.10f, oy + u * 0.20f, ox + u * 0.90f, oy + u * 0.80f),
            strokeWidth = u * 0.115f,
            tone = ClayPieceTone.Olive,
            shadowOffset = u * 0.042f
        )
        drawClayCircle(ox + u * 0.11f, oy + u * 0.52f, u * 0.068f, ClayPieceTone.Sage, shadowScale = 0.7f)
        drawClayCircle(ox + u * 0.89f, oy + u * 0.52f, u * 0.068f, ClayPieceTone.Sage, shadowScale = 0.7f)
    }
}

@Composable
fun ClayDownloadIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "download_${tint.value}", modifier = modifier) { u, ox, oy ->
        // Layer 1: Sculpted clay base tray pill
        drawClayRoundRect(
            rect = RectF(ox + u * 0.16f, oy + u * 0.68f, ox + u * 0.84f, oy + u * 0.86f),
            cornerRadius = u * 0.09f,
            tone = ClayPieceTone.SoftSage,
            shadowOffset = u * 0.045f,
            shadowBlur = u * 0.05f
        )

        // Layer 2: Plump 3D sculpted downward arrow rising proud over tray
        val arrowPath = AndroidPath().apply {
            moveTo(ox + u * 0.50f, oy + u * 0.14f)
            lineTo(ox + u * 0.50f, oy + u * 0.64f)
        }
        drawClayTubeStroke(
            path = arrowPath,
            bounds = RectF(ox + u * 0.42f, oy + u * 0.14f, ox + u * 0.58f, oy + u * 0.65f),
            strokeWidth = u * 0.135f,
            tone = ClayPieceTone.Olive,
            shadowOffset = u * 0.04f
        )
        val headPath = AndroidPath().apply {
            moveTo(ox + u * 0.27f, oy + u * 0.45f)
            lineTo(ox + u * 0.50f, oy + u * 0.69f)
            lineTo(ox + u * 0.73f, oy + u * 0.45f)
        }
        drawClayTubeStroke(
            path = headPath,
            bounds = RectF(ox + u * 0.26f, oy + u * 0.44f, ox + u * 0.74f, oy + u * 0.70f),
            strokeWidth = u * 0.13f,
            tone = ClayPieceTone.Olive,
            shadowOffset = u * 0.042f
        )
    }
}

@Composable
fun ClayUploadIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "upload_${tint.value}", modifier = modifier) { u, ox, oy ->
        // Layer 1: Sculpted clay cloud-like base pill
        drawClayRoundRect(
            rect = RectF(ox + u * 0.16f, oy + u * 0.68f, ox + u * 0.84f, oy + u * 0.86f),
            cornerRadius = u * 0.09f,
            tone = ClayPieceTone.SoftSage,
            shadowOffset = u * 0.045f,
            shadowBlur = u * 0.05f
        )

        // Layer 2: Plump 3D upward arrow layered above base tray
        val stemPath = AndroidPath().apply {
            moveTo(ox + u * 0.50f, oy + u * 0.70f)
            lineTo(ox + u * 0.50f, oy + u * 0.22f)
        }
        drawClayTubeStroke(
            path = stemPath,
            bounds = RectF(ox + u * 0.42f, oy + u * 0.20f, ox + u * 0.58f, oy + u * 0.72f),
            strokeWidth = u * 0.135f,
            tone = ClayPieceTone.Olive,
            shadowOffset = u * 0.04f
        )
        val headPath = AndroidPath().apply {
            moveTo(ox + u * 0.27f, oy + u * 0.41f)
            lineTo(ox + u * 0.50f, oy + u * 0.17f)
            lineTo(ox + u * 0.73f, oy + u * 0.41f)
        }
        drawClayTubeStroke(
            path = headPath,
            bounds = RectF(ox + u * 0.26f, oy + u * 0.16f, ox + u * 0.74f, oy + u * 0.42f),
            strokeWidth = u * 0.13f,
            tone = ClayPieceTone.Olive,
            shadowOffset = u * 0.042f
        )
    }
}

@Composable
fun ClayPlayIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    val tone = remember(tint) {
        if (tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight) ClayPieceTone.Ivory else ClayPieceTone.Olive
    }
    SculptedClayIconCanvas(cacheKey = "play_${tint.value}", modifier = modifier) { u, ox, oy ->
        val path = AndroidPath().apply {
            moveTo(ox + u * 0.24f, oy + u * 0.17f)
            quadTo(ox + u * 0.26f, oy + u * 0.10f, ox + u * 0.34f, oy + u * 0.15f)
            lineTo(ox + u * 0.83f, oy + u * 0.44f)
            quadTo(ox + u * 0.90f, oy + u * 0.50f, ox + u * 0.83f, oy + u * 0.56f)
            lineTo(ox + u * 0.34f, oy + u * 0.85f)
            quadTo(ox + u * 0.24f, oy + u * 0.90f, ox + u * 0.24f, oy + u * 0.80f)
            close()
        }
        drawClayShapePath(
            path = path,
            bounds = RectF(ox + u * 0.24f, oy + u * 0.12f, ox + u * 0.88f, oy + u * 0.88f),
            tone = tone,
            shadowOffset = u * 0.06f,
            shadowBlur = u * 0.07f
        )
    }
}

@Composable
fun ClayStopIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val tone = remember(tint) {
        if (tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight) ClayPieceTone.Ivory else ClayPieceTone.Terracotta
    }
    SculptedClayIconCanvas(cacheKey = "stop_${tint.value}", modifier = modifier) { u, ox, oy ->
        val pad = u * 0.16f
        drawClayRoundRect(
            rect = RectF(ox + pad, oy + pad, ox + u - pad, oy + u - pad),
            cornerRadius = u * 0.20f,
            tone = tone,
            shadowOffset = u * 0.06f,
            shadowBlur = u * 0.07f
        )
    }
}

@Composable
fun ClayCloseIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    val tone = remember(tint) {
        if (tint == ClayPalette.ButtonText || tint == ClayPalette.LightHighlight) ClayPieceTone.Ivory else ClayPieceTone.Olive
    }
    SculptedClayIconCanvas(cacheKey = "close_${tint.value}", modifier = modifier) { u, ox, oy ->
        val pad = u * 0.24f
        val strokeW = u * 0.16f
        val b = RectF(ox + pad, oy + pad, ox + u - pad, oy + u - pad)
        val bar1 = AndroidPath().apply {
            moveTo(b.left, b.top)
            lineTo(b.right, b.bottom)
        }
        val bar2 = AndroidPath().apply {
            moveTo(b.right, b.top)
            lineTo(b.left, b.bottom)
        }
        drawClayTubeStroke(bar1, b, strokeW, tone, u * 0.05f)
        drawClayTubeStroke(bar2, b, strokeW, tone, u * 0.05f)
    }
}

@Composable
fun ClayUpdateBadgeIcon(
    isError: Boolean = false,
    modifier: Modifier = Modifier.size(30.dp)
) {
    SculptedClayIconCanvas(cacheKey = "update_badge_$isError", modifier = modifier) { u, ox, oy ->
        val discTone = if (isError) ClayPieceTone.Terracotta else ClayPieceTone.Sage
        val arrowTone = ClayPieceTone.Ivory
        val cx = ox + u * 0.50f
        val cy = oy + u * 0.50f

        // Layer 1: Plump circular medallion
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.43f, tone = discTone, shadowScale = 1.0f)

        // Layer 2: Soft inner dish highlight
        drawClayCircle(cx = cx, cy = cy, radius = u * 0.30f, tone = if (isError) ClayPieceTone.Terracotta else ClayPieceTone.SoftSage, shadowScale = 0.2f)

        // Layer 3: Sculpted ivory update arrow sitting proud on top
        val stem = AndroidPath().apply {
            moveTo(cx, oy + u * 0.28f)
            lineTo(cx, oy + u * 0.66f)
        }
        drawClayTubeStroke(stem, RectF(cx - u * 0.06f, oy + u * 0.28f, cx + u * 0.06f, oy + u * 0.66f), u * 0.115f, arrowTone, u * 0.03f)

        val head = AndroidPath().apply {
            moveTo(ox + u * 0.33f, oy + u * 0.51f)
            lineTo(cx, oy + u * 0.69f)
            lineTo(ox + u * 0.67f, oy + u * 0.51f)
        }
        drawClayTubeStroke(head, RectF(ox + u * 0.33f, oy + u * 0.50f, ox + u * 0.67f, oy + u * 0.70f), u * 0.115f, arrowTone, u * 0.03f)
    }
}

@Composable
fun ClayShieldIcon(
    modifier: Modifier = Modifier.size(28.dp)
) {
    SculptedClayIconCanvas(cacheKey = "shield_clay", modifier = modifier) { u, ox, oy ->
        val outerPath = AndroidPath().apply {
            moveTo(ox + u * 0.50f, oy + u * 0.11f)
            lineTo(ox + u * 0.82f, oy + u * 0.23f)
            quadTo(ox + u * 0.85f, oy + u * 0.62f, ox + u * 0.50f, oy + u * 0.88f)
            quadTo(ox + u * 0.15f, oy + u * 0.62f, ox + u * 0.18f, oy + u * 0.23f)
            close()
        }
        drawClayShapePath(
            path = outerPath,
            bounds = RectF(ox + u * 0.17f, oy + u * 0.11f, ox + u * 0.83f, oy + u * 0.88f),
            tone = ClayPieceTone.Sage,
            shadowOffset = u * 0.048f,
            shadowBlur = u * 0.055f
        )

        // Inner ivory check pebble layered atop the shield
        val check = AndroidPath().apply {
            moveTo(ox + u * 0.36f, oy + u * 0.51f)
            lineTo(ox + u * 0.47f, oy + u * 0.62f)
            lineTo(ox + u * 0.66f, oy + u * 0.39f)
        }
        drawClayTubeStroke(
            path = check,
            bounds = RectF(ox + u * 0.35f, oy + u * 0.38f, ox + u * 0.67f, oy + u * 0.63f),
            strokeWidth = u * 0.105f,
            tone = ClayPieceTone.Ivory,
            shadowOffset = u * 0.03f
        )
    }
}
