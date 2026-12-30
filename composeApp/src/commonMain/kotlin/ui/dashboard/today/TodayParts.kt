package ui.dashboard.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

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
internal fun IconAction(icon: DrawableResource, description: String, colors: TodayColors, onClick: () -> Unit) {
    val painter = painterResource(icon)
    Box(
        Modifier
            .size(iconTouchSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(iconSize).drawBehind {
                with(painter) { draw(size, colorFilter = ColorFilter.tint(colors.palette.text)) }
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
    colors: TodayColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(CircleShape)
            .drawBehind { drawRect(colors.palette.button) }
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = height)
            .padding(horizontal = padding, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = style, color = { colors.palette.buttonLabel }, softWrap = false, maxLines = 1)
    }
}
