package ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_back
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle

// What the flat screens are made of. Colours come as functions, to be read while drawing: Today's can
// change on every frame.

/** Text and the main times start here, and end as far from the other side. */
internal val Edge = 28.dp
internal val TouchTarget = 44.dp

private val IconSize = 24.dp
private val LargestIconSize = 32.dp

/** Icons grow with the system's text size, up to a point. */
internal val iconSize: Dp
    @Composable get() = (IconSize * LocalDensity.current.fontScale).coerceIn(IconSize, LargestIconSize)

internal val iconTouchSize: Dp
    @Composable get() = (iconSize + 16.dp).coerceAtLeast(TouchTarget)

@Composable
internal fun IconAction(
    icon: DrawableResource,
    description: String,
    colors: () -> TwilightColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val painter = painterResource(icon)
    Box(
        modifier
            .size(iconTouchSize)
            .focusOutline({ colors().text }, corner = 100.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(iconSize).drawBehind {
                with(painter) { draw(size, colorFilter = ColorFilter.tint(colors().text)) }
            }
        )
    }
}

/** Filled, for the one thing to do next. */
@Composable
internal fun FilledButton(
    text: String,
    style: TextStyle,
    height: Dp,
    padding: Dp,
    colors: () -> TwilightColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            // Around the button, because it's filled with the colour of the line itself in the light theme.
            .focusOutline({ colors().text }, corner = 100.dp, inset = (-4).dp)
            .clip(CircleShape)
            .drawBehind { drawRect(colors().button) }
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = height)
            .padding(horizontal = padding, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = style, color = { colors().buttonLabel }, softWrap = false, maxLines = 1)
    }
}

/** Beside a [FilledButton], for the other thing to do. */
@Composable
internal fun OutlinedButton(
    text: String,
    style: TextStyle,
    height: Dp,
    padding: Dp,
    colors: () -> TwilightColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .focusOutline({ colors().text }, corner = 100.dp, inset = (-4).dp)
            .clip(CircleShape)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRoundRect(
                    color = colors().text,
                    topLeft = Offset(line / 2, line / 2),
                    size = Size(size.width - line, size.height - line),
                    cornerRadius = CornerRadius(size.height / 2),
                    style = Stroke(line),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = height)
            .padding(horizontal = padding, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = style, color = { colors().text }, softWrap = false, maxLines = 1)
    }
}

/** How tall a button across the screen is. It grows with its label. */
@Composable
internal fun wideButtonHeight(label: TextStyle): Dp =
    with(LocalDensity.current) { (label.fontSize * 1.2).toDp() + 23.dp }.coerceAtLeast(56.dp)

/** Something to tap. The line is lower than the font's own underline, and as thick as asked. */
@Composable
internal fun UnderlinedText(
    text: String,
    style: TextStyle,
    colors: () -> TwilightColors,
    modifier: Modifier = Modifier,
    thickness: Dp = 1.5.dp,
) {
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(
        text = text,
        modifier = modifier.drawBehind {
            val lines = textLayout ?: return@drawBehind
            for (index in 0 until lines.lineCount) {
                val left = lines.getLineLeft(index)
                drawRect(
                    color = colors().text,
                    topLeft = Offset(left, lines.getLineBaseline(index) + 4.dp.toPx()),
                    size = Size(lines.getLineRight(index) - left, thickness.toPx()),
                )
            }
        },
        style = style,
        color = { colors().text },
        onTextLayout = { textLayout = it },
    )
}

/** [wanted] above the bottom of the window, or more if that's too close to the system's navigation bar. */
@Composable
internal fun bottomEdge(wanted: Dp): Dp =
    (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp).coerceAtLeast(wanted)

/** The way back, above the title. */
@Composable
internal fun BackRow(colors: TwilightColors, modifier: Modifier = Modifier, onBack: () -> Unit) =
    Box(modifier.heightIn(min = 56.dp).padding(start = 18.dp)) {
        IconAction(Res.drawable.ic_back, "Back", { colors }, onBack)
    }

@Composable
internal fun ScreenTitle(text: String, colors: TwilightColors, minHeight: Dp = 48.dp) =
    Box(Modifier.heightIn(min = minHeight).padding(horizontal = Edge)) {
        BasicText(
            text = text,
            modifier = Modifier.semantics { heading() },
            style = twilightTextStyle(34, letterSpacing = -0.03),
            color = { colors.text },
        )
    }

/** Brings what's being typed in all the way out of the fades at the top and the bottom. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ClearOfFades(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { clearOfFades(density) }, content)
}

@OptIn(ExperimentalFoundationApi::class)
private fun clearOfFades(density: Density) = object : BringIntoViewSpec {
    private val above = with(density) { 16.dp.toPx() }
    private val below = with(density) { 44.dp.toPx() }

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val hiddenAbove = offset - above
        val hiddenBelow = offset + size + below - containerSize
        return when {
            hiddenAbove < 0 -> hiddenAbove
            // The start matters more when there's no room for all of it.
            hiddenBelow > 0 -> minOf(hiddenBelow, hiddenAbove)
            else -> 0f
        }
    }
}

/**
 * Fades out what goes on past the bottom, over [height] and until [fromBottom] above the edge.
 *
 * @param isCutOff whether there's more below
 */
internal fun Modifier.fadeOutBelow(height: Dp = 40.dp, fromBottom: Dp = 0.dp, isCutOff: () -> Boolean): Modifier = this
    .graphicsLayer {
        compositingStrategy = if (isCutOff()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        if (isCutOff()) {
            val end = size.height - fromBottom.toPx()
            val fade = Brush.verticalGradient(
                colors = listOf(Color.Black, Color.Transparent),
                startY = end - height.toPx(),
                endY = end,
            )
            drawRect(fade, blendMode = BlendMode.DstIn)
        }
    }

/** Fades out what has gone past the top, so it doesn't run into what's pinned there. */
internal fun Modifier.fadeOutAbove(height: Dp = 16.dp, isCutOff: () -> Boolean): Modifier = this
    .graphicsLayer {
        compositingStrategy = if (isCutOff()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        if (isCutOff()) {
            val fade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = height.toPx())
            drawRect(fade, blendMode = BlendMode.DstIn)
        }
    }

/** What a field is called, right above it. */
internal val fieldLabelStyle: TextStyle
    @Composable get() = twilightTextStyle(15, FontWeight.Medium)

/** The line under everything that can be typed in, thicker while someone does. */
internal fun Modifier.fieldLine(colors: TwilightColors, isTyping: Boolean): Modifier = drawBehind {
    val thickness = (if (isTyping) 2.dp else 1.dp).toPx()
    drawRect(
        color = colors.text,
        topLeft = Offset(0f, size.height - thickness),
        size = Size(size.width, thickness),
        alpha = if (isTyping) 1f else 0.7f,
    )
}
