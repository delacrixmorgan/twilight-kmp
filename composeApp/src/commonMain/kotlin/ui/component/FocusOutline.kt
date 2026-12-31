package ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shows where you are when going through the screen with a keyboard. Put it before what gets the focus,
 * and before any clipping.
 *
 * @param color read while drawing
 * @param corner for a shape of its own: half the height or more makes the ends round
 * @param inset how far inside the edges the line is, for what reaches the sides of the screen
 */
internal fun Modifier.focusOutline(color: () -> Color, corner: Dp = 6.dp, inset: Dp = 0.dp): Modifier =
    this then FocusOutlineElement(color, corner, inset)

private data class FocusOutlineElement(
    val color: () -> Color,
    val corner: Dp,
    val inset: Dp,
) : ModifierNodeElement<FocusOutlineNode>() {
    override fun create() = FocusOutlineNode(color, corner, inset)

    override fun update(node: FocusOutlineNode) {
        node.color = color
        node.corner = corner
        node.inset = inset
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusOutline"
    }
}

private class FocusOutlineNode(var color: () -> Color, var corner: Dp, var inset: Dp) :
    Modifier.Node(), FocusEventModifierNode, DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var hasFocus = false

    override fun onFocusEvent(focusState: FocusState) {
        if (focusState.isFocused == hasFocus) return
        hasFocus = focusState.isFocused
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        // A finger or a mouse already is where you are.
        if (!hasFocus || currentValueOf(LocalInputModeManager).inputMode != InputMode.Keyboard) return
        val line = 2.dp.toPx()
        val fromEdge = inset.toPx() + line / 2
        drawRoundRect(
            color = color(),
            topLeft = Offset(fromEdge, fromEdge),
            size = Size(size.width - fromEdge * 2, size.height - fromEdge * 2),
            cornerRadius = CornerRadius(corner.toPx().coerceAtMost(size.height / 2)),
            style = Stroke(line),
        )
    }
}
