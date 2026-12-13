package com.example.screens.tools.flip_clock.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.screens.tools.flip_clock.domain.ClockFontStyle

/**
 * Responsive geometry tokens computed from available landscape container dimensions
 * and the active pinch-to-zoom scale factor.
 * Identical across Light and Dark themes so layout never shifts on theme change.
 */
@Immutable
data class FlipClockLayoutMetrics(
    val cardWidth: Dp,
    val cardHeight: Dp,
    val cardCornerRadius: Dp,
    val seamThickness: Dp,
    val digitPairGap: Dp,
    val colonSlotWidth: Dp,
    val colonDotSize: Dp,
    val colonDotSpacing: Dp,
    val digitHeightDp: Dp,
    val amPmFontDp: Dp,
    val amPmTopPadding: Dp,
    val amPmEndPadding: Dp,
    val horizontalSafePadding: Dp,
    val verticalSafePadding: Dp,
    val supportingTextDp: Dp
)

object FlipClockLayoutCalculator {

    private const val CARD_ASPECT_RATIO = 0.68f // width / height
    private const val PAIR_GAP_FACTOR = 0.07f
    private const val COLON_WIDTH_FACTOR = 0.24f

    /**
     * Default fill fraction relative to maximum screen-safe fit so the clock opens
     * large and bold while leaving smooth headroom to pinch outward (zoom in) up to
     * 100% of the safe screen boundaries without ever overflowing.
     */
    private const val DEFAULT_FILL_FRACTION = 0.86f

    const val DEFAULT_ZOOM_SCALE = 1.0f
    const val MIN_ZOOM_SCALE = 0.60f
    const val MAX_ZOOM_SCALE = 1.18f

    fun calculate(
        maxWidth: Dp,
        maxHeight: Dp,
        showSeconds: Boolean,
        showAmPm: Boolean = false,
        fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT,
        zoomScale: Float = DEFAULT_ZOOM_SCALE
    ): FlipClockLayoutMetrics {
        // showAmPm is retained in signature for source compatibility; AM/PM now renders
        // cleanly inside the top-right corner of the minute card so layout stays symmetrical.
        @Suppress("UNUSED_VARIABLE")
        val unusedShowAmPm = showAmPm

        val horizontalPadding = (maxWidth * 0.025f).coerceIn(10.dp, 28.dp)
        val verticalPadding = (maxHeight * 0.04f).coerceIn(10.dp, 24.dp)
        val topBarReserve = (maxHeight * 0.12f).coerceIn(36.dp, 54.dp)

        val usableWidth = (maxWidth - horizontalPadding * 2f).coerceAtLeast(220.dp)
        val usableHeight = (maxHeight - verticalPadding * 2f - topBarReserve).coerceAtLeast(96.dp)

        // Total horizontal width expressed as a multiplier of a single card's width
        val digitCardsCount = if (showSeconds) 6f else 4f
        val pairGapsCount = if (showSeconds) 3f else 2f
        val colonsCount = if (showSeconds) 2f else 1f

        val totalWidthMultiplier =
            digitCardsCount +
                (pairGapsCount * PAIR_GAP_FACTOR) +
                (colonsCount * COLON_WIDTH_FACTOR)

        val maxCardWidthFromWidth = usableWidth / totalWidthMultiplier
        val maxCardHeightCap = 360.dp
        val constrainedMaxHeight = usableHeight.coerceAtMost(maxCardHeightCap)
        val maxCardWidthFromHeight = constrainedMaxHeight * CARD_ASPECT_RATIO

        // Maximum card width guaranteed to fit inside both width and height boundaries
        val maxSafeCardWidth = minOf(maxCardWidthFromWidth, maxCardWidthFromHeight)
            .coerceIn(36.dp, 245.dp)

        // Apply pinch zoom scale while guaranteeing total clock dimensions never exceed screen bounds
        val clampedZoom = zoomScale.coerceIn(MIN_ZOOM_SCALE, MAX_ZOOM_SCALE)
        val effectiveFillFraction = (DEFAULT_FILL_FRACTION * clampedZoom)
            .coerceIn(DEFAULT_FILL_FRACTION * MIN_ZOOM_SCALE, 1.0f)

        val cardWidth = (maxSafeCardWidth * effectiveFillFraction).coerceAtLeast(28.dp)
        val cardHeight = (cardWidth / CARD_ASPECT_RATIO).coerceAtMost(usableHeight)

        val cornerRadius = (cardWidth * 0.135f).coerceIn(6.dp, 26.dp)
        val seamThickness = (cardHeight * 0.017f).coerceIn(1.5.dp, 3.dp)
        val digitPairGap = (cardWidth * PAIR_GAP_FACTOR).coerceIn(2.dp, 18.dp)
        val colonSlotWidth = (cardWidth * COLON_WIDTH_FACTOR).coerceIn(10.dp, 54.dp)
        val colonDotSize = (cardWidth * 0.105f).coerceIn(4.dp, 18.dp)
        val colonDotSpacing = (cardHeight * 0.16f).coerceIn(10.dp, 42.dp)

        // Compute bold, card-filling digit height calibrated to the selected font's proportions
        // while keeping the glyph strictly inside card width and height bounds
        val digitHeightDp = (cardHeight * fontStyle.digitHeightRatio)
            .coerceIn(24.dp, cardHeight * 0.97f)

        // Compact AM/PM indicator anchored inside the top-right margin of the minute card,
        // kept strictly in the upper corner clear of both the main digit and center seam
        val amPmFontDp = (cardHeight * 0.092f).coerceIn(7.5.dp, 18.dp)
        val amPmTopPadding = (cardHeight * 0.042f).coerceIn(3.5.dp, 12.dp)
        val amPmEndPadding = (cardWidth * 0.085f).coerceIn(4.5.dp, 14.dp)

        val supportingTextDp = (maxHeight * 0.036f).coerceIn(11.5.dp, 15.dp)

        return FlipClockLayoutMetrics(
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            cardCornerRadius = cornerRadius,
            seamThickness = seamThickness,
            digitPairGap = digitPairGap,
            colonSlotWidth = colonSlotWidth,
            colonDotSize = colonDotSize,
            colonDotSpacing = colonDotSpacing,
            digitHeightDp = digitHeightDp,
            amPmFontDp = amPmFontDp,
            amPmTopPadding = amPmTopPadding,
            amPmEndPadding = amPmEndPadding,
            horizontalSafePadding = horizontalPadding,
            verticalSafePadding = verticalPadding,
            supportingTextDp = supportingTextDp
        )
    }
}
