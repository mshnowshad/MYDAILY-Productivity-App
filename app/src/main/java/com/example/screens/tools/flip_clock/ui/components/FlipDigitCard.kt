package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.ui.FlipClockLayoutMetrics
import com.example.screens.tools.flip_clock.ui.FlipClockPalette
import com.example.screens.tools.flip_clock.ui.toDigitFontSpec

private const val TOP_FLAP_DURATION_MS = 165
private const val BOTTOM_FLAP_DURATION_MS = 185
private const val CAMERA_DISTANCE_MULTIPLIER = 12f

/**
 * Exact integer pixel partition of a split-flap card so the top and bottom halves
 * meet seamlessly at the vertical midpoint and combine to render ONE complete digit
 * (even when the total pixel height is an odd integer).
 */
internal data class SplitPanelGeometry(
    val fullWidthPx: Int,
    val fullHeightPx: Int,
    val topHalfHeightPx: Int,
    val bottomHalfHeightPx: Int,
    val bottomContentOffsetYPx: Int
)

internal fun computeSplitPanelGeometry(fullWidthPx: Int, fullHeightPx: Int): SplitPanelGeometry {
    val safeWidth = fullWidthPx.coerceAtLeast(2)
    val safeHeight = fullHeightPx.coerceAtLeast(2)
    val topHalf = safeHeight / 2
    val bottomHalf = safeHeight - topHalf
    return SplitPanelGeometry(
        fullWidthPx = safeWidth,
        fullHeightPx = safeHeight,
        topHalfHeightPx = topHalf,
        bottomHalfHeightPx = bottomHalf,
        bottomContentOffsetYPx = -topHalf
    )
}

/**
 * Reusable mechanical split-flap digit card.
 *
 * Each card renders ONE complete digit split cleanly across its vertical midpoint:
 * - Upper panel displays strictly the top 50% of the full-card-height glyph.
 * - Lower panel displays strictly the bottom 50% of the full-card-height glyph.
 * - A horizontal mechanical seam separates the upper and lower halves at the exact center.
 *
 * During a digit transition (and ONLY for digits whose value changes):
 * 1. Static upper half reveals the top half of the incoming [digit].
 * 2. Static lower half holds the bottom half of the outgoing digit until covered.
 * 3. Animated upper flap (outgoing digit's top half) folds down around the center seam (0° -> -90°).
 * 4. Animated lower flap (incoming digit's bottom half) unfolds down from the center seam (90° -> 0°).
 */
@Composable
fun FlipDigitCard(
    digit: Char,
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette,
    modifier: Modifier = Modifier,
    fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT,
    topEndBadgeText: String? = null
) {
    var currentDigit by remember { mutableStateOf(digit) }
    var previousDigit by remember { mutableStateOf(digit) }
    var isFlipping by remember { mutableStateOf(false) }
    val flipProgress = remember { Animatable(1f) }

    LaunchedEffect(digit) {
        if (digit != currentDigit) {
            previousDigit = currentDigit
            currentDigit = digit
            isFlipping = true
            try {
                flipProgress.snapTo(0f)
                flipProgress.animateTo(
                    targetValue = 0.5f,
                    animationSpec = tween(
                        durationMillis = TOP_FLAP_DURATION_MS,
                        easing = FastOutLinearInEasing
                    )
                )
                flipProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = BOTTOM_FLAP_DURATION_MS,
                        easing = LinearOutSlowInEasing
                    )
                )
            } finally {
                previousDigit = currentDigit
                isFlipping = false
                flipProgress.snapTo(1f)
            }
        }
    }

    val density = LocalDensity.current
    val cameraDistancePx = remember(density) { CAMERA_DISTANCE_MULTIPLIER * density.density }

    // Exact pixel split geometry guarantees zero pixel duplication or misalignment
    val splitGeometry = remember(metrics.cardWidth, metrics.cardHeight, density) {
        with(density) {
            computeSplitPanelGeometry(
                fullWidthPx = metrics.cardWidth.roundToPx(),
                fullHeightPx = metrics.cardHeight.roundToPx()
            )
        }
    }

    // Convert mechanical card digit height directly to font size without double-scaling
    // by system fontScale so the single digit always fits cleanly inside the card bounds.
    val digitFontSize = remember(metrics.digitHeightDp, density) {
        with(density) { (metrics.digitHeightDp.toPx() / density.fontScale).toSp() }
    }

    val fontSpec = remember(fontStyle) { fontStyle.toDigitFontSpec() }

    val digitTextStyle = remember(digitFontSize, palette.digitText, fontSpec) {
        TextStyle(
            fontFamily = fontSpec.fontFamily,
            fontWeight = fontSpec.fontWeight,
            fontSize = digitFontSize,
            lineHeight = digitFontSize,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            ),
            letterSpacing = fontSpec.letterSpacing,
            color = palette.digitText,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    val fullCardShape = remember(metrics.cardCornerRadius) {
        RoundedCornerShape(metrics.cardCornerRadius)
    }
    val topHalfShape = remember(metrics.cardCornerRadius) {
        RoundedCornerShape(
            topStart = metrics.cardCornerRadius,
            topEnd = metrics.cardCornerRadius
        )
    }
    val bottomHalfShape = remember(metrics.cardCornerRadius) {
        RoundedCornerShape(
            bottomStart = metrics.cardCornerRadius,
            bottomEnd = metrics.cardCornerRadius
        )
    }

    val upperBrush = remember(palette.cardUpperTop, palette.cardUpperBottom) {
        Brush.verticalGradient(listOf(palette.cardUpperTop, palette.cardUpperBottom))
    }
    val lowerBrush = remember(palette.cardLowerTop, palette.cardLowerBottom) {
        Brush.verticalGradient(listOf(palette.cardLowerTop, palette.cardLowerBottom))
    }

    Box(
        modifier = modifier
            .size(width = metrics.cardWidth, height = metrics.cardHeight)
    ) {
        // Layer 1: Static Upper Half (top 50% of currentDigit)
        DigitHalfPanel(
            digit = currentDigit,
            isTopHalf = true,
            geometry = splitGeometry,
            shape = topHalfShape,
            panelBrush = upperBrush,
            textStyle = digitTextStyle,
            shadowColor = palette.flapShadowColor,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Layer 2: Static Lower Half (bottom 50% of previousDigit while flipping, else currentDigit)
        DigitHalfPanel(
            digit = if (isFlipping) previousDigit else currentDigit,
            isTopHalf = false,
            geometry = splitGeometry,
            shape = bottomHalfShape,
            panelBrush = lowerBrush,
            textStyle = digitTextStyle,
            shadowColor = palette.flapShadowColor,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Layers 3 & 4: Active 3D split-flap leaves (only composed while this card is flipping)
        if (isFlipping) {
            // Layer 3: Falling Upper Flap (top 50% of previousDigit, pivots on center seam: 0° -> -90°)
            DigitHalfPanel(
                digit = previousDigit,
                isTopHalf = true,
                geometry = splitGeometry,
                shape = topHalfShape,
                panelBrush = upperBrush,
                textStyle = digitTextStyle,
                shadowColor = palette.flapShadowColor,
                shadowAlphaProvider = {
                    val p = flipProgress.value
                    if (p < 0.5f) {
                        (p / 0.5f).coerceIn(0f, 1f) * if (palette.isDark) 0.44f else 0.24f
                    } else {
                        0f
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val p = flipProgress.value
                        if (p < 0.5f) {
                            val phase = (p / 0.5f).coerceIn(0f, 1f)
                            alpha = 1f
                            rotationX = -90f * phase
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            cameraDistance = cameraDistancePx
                        } else {
                            alpha = 0f
                            rotationX = -90f
                        }
                    }
            )

            // Layer 4: Landing Lower Flap (bottom 50% of currentDigit, pivots on center seam: 90° -> 0°)
            DigitHalfPanel(
                digit = currentDigit,
                isTopHalf = false,
                geometry = splitGeometry,
                shape = bottomHalfShape,
                panelBrush = lowerBrush,
                textStyle = digitTextStyle,
                shadowColor = palette.flapShadowColor,
                shadowAlphaProvider = {
                    val p = flipProgress.value
                    if (p >= 0.5f) {
                        val remaining = (1f - ((p - 0.5f) / 0.5f)).coerceIn(0f, 1f)
                        remaining * if (palette.isDark) 0.36f else 0.18f
                    } else {
                        0f
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        val p = flipProgress.value
                        if (p >= 0.5f) {
                            val phase = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)
                            alpha = 1f
                            rotationX = 90f * (1f - phase)
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            cameraDistance = cameraDistancePx
                        } else {
                            alpha = 0f
                            rotationX = 90f
                        }
                    }
            )
        }

        // Crisp horizontal mechanical split seam through the exact vertical midpoint of the card
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(metrics.seamThickness)
                .background(palette.seamColor)
        )

        // Subtle tactile highlight edge along the seam for 3D mechanical realism
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(0.5.dp)
                .background(palette.seamHighlight)
        )

        // Minimalist mechanical hinge notches on left and right edges of the seam
        val hingeWidth = (metrics.cardWidth * 0.032f).coerceIn(2.dp, 4.dp)
        val hingeHeight = (metrics.cardHeight * 0.068f).coerceIn(6.dp, 12.dp)
        val hingeShape = RoundedCornerShape(1.5.dp)

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = hingeWidth, height = hingeHeight)
                .clip(hingeShape)
                .background(palette.hingeColor)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = hingeWidth, height = hingeHeight)
                .clip(hingeShape)
                .background(palette.hingeColor)
        )

        // Optional compact AM/PM text placed in the top-right corner of the minute card
        // (shown strictly in 12-hour format, positioned cleanly clear of the digit and seam)
        if (topEndBadgeText != null) {
            val badgeFontSize = remember(metrics.amPmFontDp, density) {
                with(density) { (metrics.amPmFontDp.toPx() / density.fontScale).toSp() }
            }
            Text(
                text = topEndBadgeText,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = badgeFontSize,
                    lineHeight = badgeFontSize,
                    letterSpacing = 0.6.sp,
                    color = palette.amPmText,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = metrics.amPmTopPadding,
                        end = metrics.amPmEndPadding
                    )
                    .testTag("flip_clock_ampm_badge")
            )
        }

        // Crisp subtle rounded card border drawn over panels so every card outline stays clear
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = if (palette.isDark) 1.dp else 1.25.dp,
                    color = palette.cardBorder,
                    shape = fullCardShape
                )
        )
    }
}

/**
 * Renders strictly one half (top 50% OR bottom 50%) of a full-card-height digit.
 *
 * Uses explicit pixel [layout] placement instead of [Modifier.requiredSize] so the
 * full-height digit is NEVER recentered inside the half-panel:
 * - Top half places the full digit box at y = 0 (clips y = 0 .. topHalfHeightPx).
 * - Bottom half places the full digit box at y = -topHalfHeightPx (clips y = topHalfHeightPx .. fullHeightPx).
 */
@Composable
private fun DigitHalfPanel(
    digit: Char,
    isTopHalf: Boolean,
    geometry: SplitPanelGeometry,
    shape: Shape,
    panelBrush: Brush,
    textStyle: TextStyle,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    shadowAlphaProvider: (() -> Float)? = null
) {
    val panelHeightPx = if (isTopHalf) geometry.topHalfHeightPx else geometry.bottomHalfHeightPx
    val contentOffsetYPx = if (isTopHalf) 0 else geometry.bottomContentOffsetYPx
    val density = LocalDensity.current
    val panelWidthDp = with(density) { geometry.fullWidthPx.toDp() }
    val panelHeightDp = with(density) { panelHeightPx.toDp() }

    Box(
        modifier = modifier
            .size(width = panelWidthDp, height = panelHeightDp)
            .clip(shape)
            .background(brush = panelBrush)
            .drawWithContent {
                drawContent()
                val shadeAlpha = shadowAlphaProvider?.invoke() ?: 0f
                if (shadeAlpha > 0f) {
                    drawRect(color = shadowColor.copy(alpha = shadeAlpha))
                }
            }
    ) {
        Box(
            modifier = Modifier.layout { measurable, _ ->
                val placeable = measurable.measure(
                    Constraints.fixed(
                        width = geometry.fullWidthPx,
                        height = geometry.fullHeightPx
                    )
                )
                layout(width = geometry.fullWidthPx, height = panelHeightPx) {
                    placeable.place(x = 0, y = contentOffsetYPx)
                }
            },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = digit.toString(),
                style = textStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
