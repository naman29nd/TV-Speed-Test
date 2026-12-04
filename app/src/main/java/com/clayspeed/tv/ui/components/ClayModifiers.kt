package com.clayspeed.tv.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.clayspeed.tv.ui.theme.ClayPalette
import kotlin.math.ceil

enum class ClayTone {
    Cream,
    Sage,
    Recessed,
    Error
}

/**
 * When true, all ClayFocusableButton instances in the subtree cannot receive D-pad focus.
 * Used to strictly trap focus inside active modal dialogs/overlays.
 */
val LocalModalBlocked = compositionLocalOf { false }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClayModalContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    CompositionLocalProvider(LocalModalBlocked provides false) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0x6620241B))
                .focusGroup()
                .focusProperties {
                    exit = { FocusRequester.Cancel }
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Renders genuine soft-molded Claymorphism using a pre-baked ImageBitmap cached once per
 * (width, height, cornerRadius, tone) inside drawWithCache.
 *
 * Because all Gaussian BlurMaskFilter outer shadows, inner pillow shadows, and upper-left
 * specular clay highlights are rasterized once into the cached bitmap, runtime animation and
 * D-pad focus scaling execute as a single GPU texture blit at high frame rates.
 */
fun Modifier.claySurface(
    cornerRadius: Dp = 26.dp,
    tone: ClayTone = ClayTone.Cream,
    isFocused: Boolean = false,
    isPressed: Boolean = false,
    isHighlighted: Boolean = false,
    elevationScale: Float = 1f
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.5f)

    if (w <= 1f || h <= 1f) {
        return@drawWithCache onDrawBehind {}
    }

    val shadowPadPx = if (tone == ClayTone.Recessed) 4.dp.toPx() else (20.dp.toPx() * elevationScale)
    val pad = ceil(shadowPadPx).toInt()
    val bmpW = (ceil(w).toInt() + pad * 2).coerceAtLeast(2)
    val bmpH = (ceil(h).toInt() + pad * 2).coerceAtLeast(2)

    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val bodyRect = RectF(pad.toFloat(), pad.toFloat(), pad + w, pad + h)
    val bodyPath = AndroidPath().apply {
        addRoundRect(bodyRect, radiusPx, radiusPx, AndroidPath.Direction.CW)
    }

    val (topHex, midHex, botHex, innerLightHex, innerDarkHex) = when (tone) {
        ClayTone.Cream -> listOf(
            0xFFFCF7EE.toInt(),
            0xFFF4ECDD.toInt(),
            0xFFE8DEC9.toInt(),
            0xEEFFFDF7.toInt(),
            0x99BFB198.toInt()
        )
        ClayTone.Sage -> listOf(
            0xFF9EAB82.toInt(),
            0xFF87956B.toInt(),
            0xFF707E55.toInt(),
            0x88C8D4B2.toInt(),
            0xA8465432.toInt()
        )
        ClayTone.Recessed -> listOf(
            0xFFD9CFBC.toInt(),
            0xFFE2D9C7.toInt(),
            0xFFEAE2D1.toInt(),
            0xD0FFFBF2.toInt(),
            0xA0B3A58E.toInt()
        )
        ClayTone.Error -> listOf(
            0xFFCC7C6D.toInt(),
            0xFFB86556.toInt(),
            0xFF9C4E40.toInt(),
            0x88F0B4A8.toInt(),
            0xAA6A2C21.toInt()
        )
    }

    if (tone != ClayTone.Recessed) {
        // 1. Soft feathered drop shadow cast onto the cream surface (down-right)
        val dropPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = 0x99B5A78F.toInt()
            maskFilter = BlurMaskFilter(11.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(4.5.dp.toPx(), 7.5.dp.toPx())
        canvas.drawPath(bodyPath, dropPaint)
        canvas.restore()

        // 2. Soft top-left light halo behind the clay object
        val bloomPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = 0xCCFFFBF2.toInt()
            maskFilter = BlurMaskFilter(8.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(-3.5.dp.toPx(), -4.5.dp.toPx())
        canvas.drawPath(bodyPath, bloomPaint)
        canvas.restore()
    }

    // 3. Inflated clay body dome fill
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
        shader = LinearGradient(
            bodyRect.left,
            bodyRect.top,
            bodyRect.right,
            bodyRect.bottom,
            intArrayOf(topHex, midHex, botHex),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(bodyPath, fillPaint)

    // 4. True molded clay inner shading (clipped strictly inside the rounded clay shape)
    canvas.save()
    canvas.clipPath(bodyPath)

    val minDim = minOf(w, h)
    val depthScale = (minDim / 70.dp.toPx()).coerceIn(0.45f, 1.15f)
    val strokeBand = 16.dp.toPx() * depthScale
    val halfBand = strokeBand * 0.5f
    val innerBlur = (7.dp.toPx() * depthScale).coerceAtLeast(1f)
    val shiftX = 5.5.dp.toPx() * depthScale
    val shiftY = 6.5.dp.toPx() * depthScale

    if (tone != ClayTone.Recessed) {
        // Soft bottom-right INNER shadow giving puffy physical thickness
        val innerShadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand
            color = innerDarkHex
            maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
        }
        val darkRing = RectF(
            bodyRect.left - halfBand - shiftX,
            bodyRect.top - halfBand - shiftY,
            bodyRect.right + halfBand - shiftX,
            bodyRect.bottom + halfBand - shiftY
        )
        canvas.drawRoundRect(darkRing, radiusPx + halfBand, radiusPx + halfBand, innerShadowPaint)

        // Soft top-left INNER highlight for domed clay cushion sheen
        val innerLightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand * 0.9f
            color = innerLightHex
            maskFilter = BlurMaskFilter(innerBlur * 0.85f, BlurMaskFilter.Blur.NORMAL)
        }
        val lightRing = RectF(
            bodyRect.left - halfBand + shiftX,
            bodyRect.top - halfBand + shiftY,
            bodyRect.right + halfBand + shiftX,
            bodyRect.bottom + halfBand + shiftY
        )
        canvas.drawRoundRect(lightRing, radiusPx + halfBand, radiusPx + halfBand, innerLightPaint)
    } else {
        // Recessed clay cavity: dark inner shadow on top-left, light bevel on bottom-right
        val cavityDarkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand
            color = innerDarkHex
            maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
        }
        val cavityDarkRing = RectF(
            bodyRect.left - halfBand + shiftX * 0.85f,
            bodyRect.top - halfBand + shiftY * 0.85f,
            bodyRect.right + halfBand + shiftX * 0.85f,
            bodyRect.bottom + halfBand + shiftY * 0.85f
        )
        canvas.drawRoundRect(cavityDarkRing, radiusPx + halfBand, radiusPx + halfBand, cavityDarkPaint)

        val cavityLightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand * 0.85f
            color = innerLightHex
            maskFilter = BlurMaskFilter(innerBlur * 0.85f, BlurMaskFilter.Blur.NORMAL)
        }
        val cavityLightRing = RectF(
            bodyRect.left - halfBand - shiftX * 0.85f,
            bodyRect.top - halfBand - shiftY * 0.85f,
            bodyRect.right + halfBand - shiftX * 0.85f,
            bodyRect.bottom + halfBand - shiftY * 0.85f
        )
        canvas.drawRoundRect(cavityLightRing, radiusPx + halfBand, radiusPx + halfBand, cavityLightPaint)
    }

    canvas.restore()

    val imageBitmap = bitmap.asImageBitmap()
    val focusStrokeWidth = 2.8.dp.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)

    onDrawBehind {
        // Subtle extra shadow lift when focused or press-dim when pressed
        if (isFocused && tone != ClayTone.Recessed) {
            drawRoundRect(
                color = ClayPalette.DeepWarmShadow.copy(alpha = 0.25f),
                topLeft = Offset(4.dp.toPx(), 7.dp.toPx()),
                size = Size(w + 2.dp.toPx(), h + 2.dp.toPx()),
                cornerRadius = corner
            )
        }

        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(-pad, -pad),
            dstSize = IntSize(bmpW, bmpH),
            alpha = if (isPressed) 0.94f else 1f
        )

        if (isHighlighted && !isFocused) {
            drawRoundRect(
                color = ClayPalette.PrimarySage.copy(alpha = 0.72f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        if (isFocused) {
            val inset = -4.dp.toPx()
            val focusRadius = radiusPx + 4.dp.toPx()
            drawRoundRect(
                color = ClayPalette.FocusAccent,
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius(focusRadius, focusRadius),
                style = Stroke(width = focusStrokeWidth)
            )
        }
    }
}

@Composable
fun ClayFocusableButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    tone: ClayTone = ClayTone.Cream,
    cornerRadius: Dp = 26.dp,
    reduceMotion: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    onFocusChangedCallback: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val modalBlocked = LocalModalBlocked.current
    val canReceiveFocus = enabled && !modalBlocked

    val targetScale = when {
        !enabled -> 1f
        isPressed -> 0.955f
        isFocused -> 1.045f
        else -> 1f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 40)
        } else if (isPressed) {
            tween(durationMillis = 85)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "clayButtonScale"
    )

    val reqModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .then(reqModifier)
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (!state.isFocused) isPressed = false
                onFocusChangedCallback?.invoke(state.isFocused)
            }
            .onPreviewKeyEvent { event ->
                if (!enabled) return@onPreviewKeyEvent false
                val isSelectKey = event.key == Key.DirectionCenter ||
                    event.key == Key.Enter ||
                    event.key == Key.NumPadEnter ||
                    event.key == Key.Spacebar
                if (!isSelectKey) return@onPreviewKeyEvent false

                when (event.type) {
                    KeyEventType.KeyDown -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            isPressed = true
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        isPressed = false
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            onClick()
                        }
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> isPressed = true
                            PointerEventType.Release -> {
                                val wasPressed = isPressed
                                isPressed = false
                                if (wasPressed) onClick()
                            }
                            PointerEventType.Exit -> isPressed = false
                        }
                    }
                }
            }
            .semantics { role = Role.Button }
            .focusProperties { canFocus = canReceiveFocus }
            .focusable(enabled = canReceiveFocus, interactionSource = interactionSource)
            .claySurface(
                cornerRadius = cornerRadius,
                tone = tone,
                isFocused = isFocused,
                isPressed = isPressed
            )
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}
