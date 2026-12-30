package ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.red_hat_display_medium
import twilight.composeapp.generated.resources.red_hat_display_regular
import twilight.composeapp.generated.resources.red_hat_display_semibold

private const val TABULAR_DIGITS = "tnum"
private const val LARGEST_GROWN_SIZE = 40f

/** Red Hat Display's own, in em. */
private const val FONT_LINE_HEIGHT = 1.323

private val redHatDisplay: FontFamily
    @Composable get() = FontFamily(
        Font(Res.font.red_hat_display_regular, weight = FontWeight.Normal),
        Font(Res.font.red_hat_display_medium, weight = FontWeight.Medium),
        Font(Res.font.red_hat_display_semibold, weight = FontWeight.SemiBold),
    )

/**
 * Text in Red Hat Display, with digits all as wide as each other so times don't jitter.
 *
 * @param size at the system's normal text size; larger settings follow [grownSize]
 * @param letterSpacing in em, as is [lineHeight]
 * @param growsTo where it stops growing with the system's setting, if that's before 40: 1.5 is 150%
 */
@Composable
fun twilightTextStyle(
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Double = 0.0,
    lineHeight: Double = 1.2,
    growsTo: Float = Float.POSITIVE_INFINITY,
): TextStyle = TextStyle(
    fontFamily = redHatDisplay,
    fontWeight = weight,
    fontSize = with(LocalDensity.current) { grownSize(size.toFloat(), size.sp.toDp().value, growsTo).dp.toSp() },
    fontFeatureSettings = TABULAR_DIGITS,
    letterSpacing = letterSpacing.em,
    lineHeight = lineHeight.em,
    // Every line exactly as tall as asked, the first and last too, so things can be placed by it.
    // Trimming is what makes a line shorter than the font's own, but it would also shorten a taller one.
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = if (lineHeight < FONT_LINE_HEIGHT) LineHeightStyle.Trim.Both else LineHeightStyle.Trim.None,
        mode = LineHeightStyle.Mode.Tight,
    ),
)

/**
 * Text follows the system's text size until it reaches 40, and what's already that big stays as it
 * is. So names can double while the big times hold still.
 *
 * @param systemSize what the system would make of [size]
 */
internal fun grownSize(size: Float, systemSize: Float, growsTo: Float = Float.POSITIVE_INFINITY): Float =
    if (size >= LARGEST_GROWN_SIZE) size else systemSize.coerceAtMost(minOf(LARGEST_GROWN_SIZE, size * growsTo))

/** Material's own sizes, for the components and screens that still use them. */
val AppTypography: Typography
    @Composable get() = Typography(
        displayLarge = twilightTextStyle(57, letterSpacing = -0.04, lineHeight = 1.12),
        displayMedium = twilightTextStyle(45, letterSpacing = -0.04, lineHeight = 1.16),
        displaySmall = twilightTextStyle(36, letterSpacing = -0.03, lineHeight = 1.22),
        headlineLarge = twilightTextStyle(32, letterSpacing = -0.03, lineHeight = 1.25),
        headlineMedium = twilightTextStyle(28, letterSpacing = -0.02, lineHeight = 1.29),
        headlineSmall = twilightTextStyle(24, letterSpacing = -0.02, lineHeight = 1.33),
        titleLarge = twilightTextStyle(22, FontWeight.Medium, lineHeight = 1.27),
        titleMedium = twilightTextStyle(16, FontWeight.Medium, lineHeight = 1.5),
        titleSmall = twilightTextStyle(14, FontWeight.Medium, lineHeight = 1.43),
        bodyLarge = twilightTextStyle(16, FontWeight.Medium, lineHeight = 1.5),
        bodyMedium = twilightTextStyle(14, FontWeight.Medium, lineHeight = 1.43),
        bodySmall = twilightTextStyle(12, FontWeight.Medium, lineHeight = 1.33),
        labelLarge = twilightTextStyle(14, FontWeight.SemiBold, lineHeight = 1.43),
        labelMedium = twilightTextStyle(12, FontWeight.Medium, lineHeight = 1.33),
        labelSmall = twilightTextStyle(11, FontWeight.Medium, lineHeight = 1.45),
    )

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
