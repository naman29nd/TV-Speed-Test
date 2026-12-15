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
import androidx.compose.ui.focus.FocusDirection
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
    Olive,
    Amber,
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
                    // Trap directional D-pad navigation inside the modal while allowing Android TV Back (FocusDirection.Exit) to trigger BackHandler.
                    exit = { direction ->
                        if (direction == FocusDirection.Exit) {
                            FocusRequester.Default
                        } else {
                            FocusRequester.Cancel
                        }
                    }
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

private data class ClaySurfacePalette(
    val topHex: Int,
    val midHex: Int,
    val botHex: Int,
    val innerLightHex: Int,
    val innerDarkHex: Int
)

/**
 * Renders genuine soft-molded Claymorphism using a pre-baked ImageBitmap cached once per
 * (width, height, cornerRadius, tone) inside drawWithCache.
 *
 * Uses two-pass cast shadows (tight contact grounding + soft warm ambient spread) together with
 * clipped upper-left specular cushions and lower-right underside thickness, rasterized once so
 * TV D-pad motion runs as a single GPU texture blit at high frame rates.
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

    val minDim = minOf(w, h)
    val depthScale = (minDim / 64.dp.toPx()).coerceIn(0.32f, 1.15f)
    val shadowPadPx = if (tone == ClayTone.Recessed) {
        4.dp.toPx()
    } else {
        (22.dp.toPx() * elevationScale * depthScale.coerceAtLeast(0.60f))
    }
    val pad = ceil(shadowPadPx).toInt()
    val bmpW = (ceil(w).toInt() + pad * 2).coerceAtLeast(2)
    val bmpH = (ceil(h).toInt() + pad * 2).coerceAtLeast(2)

    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val bodyRect = RectF(pad.toFloat(), pad.toFloat(), pad + w, pad + h)
    val bodyPath = AndroidPath().apply {
        addRoundRect(bodyRect, radiusPx, radiusPx, AndroidPath.Direction.CW)
    }

    val colors = when (tone) {
        ClayTone.Cream -> ClaySurfacePalette(
            topHex = 0xFFFFFBF3.toInt(),
            midHex = 0xFFF5EDE0.toInt(),
            botHex = 0xFFE6DAC4.toInt(),
            innerLightHex = 0xF5FFFEFA.toInt(),
            innerDarkHex = 0xB8B5A58A.toInt()
        )
        ClayTone.Sage -> ClaySurfacePalette(
            topHex = 0xFFA2AF86.toInt(),
            midHex = 0xFF88966B.toInt(),
            botHex = 0xFF6E7C53.toInt(),
            innerLightHex = 0x99CEDAC0.toInt(),
            innerDarkHex = 0xBD42502E.toInt()
        )
        ClayTone.Olive -> ClaySurfacePalette(
            topHex = 0xFF66764E.toInt(),
            midHex = 0xFF52613C.toInt(),
            botHex = 0xFF3E4B2C.toInt(),
            innerLightHex = 0x8096A87D.toInt(),
            innerDarkHex = 0xCC28321A.toInt()
        )
        ClayTone.Amber -> ClaySurfacePalette(
            topHex = 0xFFCB9C5A.toInt(),
            midHex = 0xFFB88846.toInt(),
            botHex = 0xFF986D31.toInt(),
            innerLightHex = 0x88EBD0A4.toInt(),
            innerDarkHex = 0xBA684617.toInt()
        )
        ClayTone.Recessed -> ClaySurfacePalette(
            topHex = 0xFFD5C9B3.toInt(),
            midHex = 0xFFDFD5C1.toInt(),
            botHex = 0xFFEAE1CF.toInt(),
            innerLightHex = 0xD8FFFDF7.toInt(),
            innerDarkHex = 0xBA9F9177.toInt()
        )
        ClayTone.Error -> ClaySurfacePalette(
            topHex = 0xFFCC7A6B.toInt(),
            midHex = 0xFFB86556.toInt(),
            botHex = 0xFF9A4D3E.toInt(),
            innerLightHex = 0x8EF3BEB3.toInt(),
            innerDarkHex = 0xC064281D.toInt()
        )
    }

    if (tone != ClayTone.Recessed) {
        val shadowScale = elevationScale * depthScale.coerceAtLeast(0.55f)
        // 1a. Broad warm ambient shadow on canvas surface
        val ambientPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = 0x86AE9F85.toInt()
            maskFilter = BlurMaskFilter((12.5.dp.toPx() * shadowScale).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(5.5.dp.toPx() * shadowScale, 9.dp.toPx() * shadowScale)
        canvas.drawPath(bodyPath, ambientPaint)
        canvas.restore()

        // 1b. Tighter contact shadow directly under lower-right clay rim for crisp physical lift
        val contactPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = 0x629E8E72.toInt()
            maskFilter = BlurMaskFilter((4.2.dp.toPx() * shadowScale).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(2.2.dp.toPx() * shadowScale, 3.8.dp.toPx() * shadowScale)
        canvas.drawPath(bodyPath, contactPaint)
        canvas.restore()

        // 2. Soft top-left ivory catchlight bloom behind object
        val bloomPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = 0xDCFFFDF7.toInt()
            maskFilter = BlurMaskFilter((7.5.dp.toPx() * shadowScale).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(-3.dp.toPx() * shadowScale, -4.dp.toPx() * shadowScale)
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
            intArrayOf(colors.topHex, colors.midHex, colors.botHex),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(bodyPath, fillPaint)

    // 4. Clipped inner clay cushion bevel (thick matte ceramic curvature)
    canvas.save()
    canvas.clipPath(bodyPath)

    val strokeBand = 14.5.dp.toPx() * depthScale
    val halfBand = strokeBand * 0.5f
    val innerBlur = (5.8.dp.toPx() * depthScale).coerceAtLeast(1f)
    val shiftX = 5.0.dp.toPx() * depthScale
    val shiftY = 6.0.dp.toPx() * depthScale

    if (tone != ClayTone.Recessed) {
        // Bottom-right underside cushion shadow inside shape
        val innerShadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand
            color = colors.innerDarkHex
            maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
        }
        val darkRing = RectF(
            bodyRect.left - halfBand - shiftX,
            bodyRect.top - halfBand - shiftY,
            bodyRect.right + halfBand - shiftX,
            bodyRect.bottom + halfBand - shiftY
        )
        canvas.drawRoundRect(darkRing, radiusPx + halfBand, radiusPx + halfBand, innerShadowPaint)

        // Upper-left sculpted ivory light rim inside shape
        val innerLightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand * 0.85f
            color = colors.innerLightHex
            maskFilter = BlurMaskFilter((innerBlur * 0.78f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val lightRing = RectF(
            bodyRect.left - halfBand + shiftX,
            bodyRect.top - halfBand + shiftY,
            bodyRect.right + halfBand + shiftX,
            bodyRect.bottom + halfBand + shiftY
        )
        canvas.drawRoundRect(lightRing, radiusPx + halfBand, radiusPx + halfBand, innerLightPaint)
    } else {
        // Carved clay dish: shadow falls inside top-left rim, highlight catches bottom-right lip
        val cavityDarkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand * 1.05f
            color = colors.innerDarkHex
            maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
        }
        val cavityDarkRing = RectF(
            bodyRect.left - halfBand + shiftX * 0.90f,
            bodyRect.top - halfBand + shiftY * 0.90f,
            bodyRect.right + halfBand + shiftX * 0.90f,
            bodyRect.bottom + halfBand + shiftY * 0.90f
        )
        canvas.drawRoundRect(cavityDarkRing, radiusPx + halfBand, radiusPx + halfBand, cavityDarkPaint)

        val cavityLightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokeBand * 0.82f
            color = colors.innerLightHex
            maskFilter = BlurMaskFilter((innerBlur * 0.8f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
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
    val corner = CornerRadius(radiusPx, radiusPx)

    onDrawBehind {
        if (isFocused && tone != ClayTone.Recessed) {
            // Soft outer clay halo lift underneath focused button
            drawRoundRect(
                color = ClayPalette.DeepWarmShadow.copy(alpha = 0.22f),
                topLeft = Offset(3.dp.toPx(), 6.dp.toPx()),
                size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
                cornerRadius = CornerRadius(radiusPx + 4.dp.toPx(), radiusPx + 4.dp.toPx())
            )
            // Sculpted outer cream cushion aura before olive collar
            val haloInset = -5.5.dp.toPx()
            drawRoundRect(
                color = ClayPalette.LightHighlight.copy(alpha = 0.65f),
                topLeft = Offset(haloInset, haloInset),
                size = Size(w - haloInset * 2f, h - haloInset * 2f),
                cornerRadius = CornerRadius(radiusPx + 5.5.dp.toPx(), radiusPx + 5.5.dp.toPx()),
                style = Stroke(width = 4.5.dp.toPx())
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
                color = ClayPalette.PrimarySage.copy(alpha = 0.78f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }

        if (isFocused) {
            // Molded deep-olive clay focus rim hugged cleanly to the elevated button
            val inset = -2.2.dp.toPx()
            val focusRadius = radiusPx + 2.2.dp.toPx()
            drawRoundRect(
                color = ClayPalette.FocusAccent.copy(alpha = 0.92f),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius(focusRadius, focusRadius),
                style = Stroke(width = 3.2.dp.toPx())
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
