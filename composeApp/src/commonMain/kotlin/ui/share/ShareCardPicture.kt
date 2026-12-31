package ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.daylight.ShareCard
import ui.theme.lightColors
import ui.theme.marigold
import ui.theme.twilightTextStyle

/** Sharp on any phone, and small enough for a chat app to leave as it is. */
private const val PIXELS_PER_DP = 3f

/** @param height at least: with more people than fit, the card gets taller */
internal enum class ShareCardSizes(
    val width: Dp,
    val height: Dp,
    val inside: Dp,
    val time: Int,
    val text: Int,
    /** "am" or "pm" beside your own time, and beside other people's. */
    val half: Int,
    val smallHalf: Int,
    /** What puts "am" or "pm" level with the top of the digits. */
    val halfTop: Dp,
    val aroundTime: Dp,
    val aboveLine: Dp,
    val belowLine: Dp,
    val betweenPeople: Dp,
) {
    OnScreen(
        width = 334.dp, height = 400.dp, inside = 27.dp,
        time = 88, text = 17, half = 18, smallHalf = 14, halfTop = 14.dp,
        aroundTime = 3.dp, aboveLine = 19.dp, belowLine = 15.dp, betweenPeople = 11.5.dp,
    ),
    AsSent(
        width = 480.dp, height = 600.dp, inside = 40.dp,
        time = 128, text = 22, half = 26, smallHalf = 18, halfTop = 20.dp,
        aroundTime = 4.dp, aboveLine = 33.dp, belowLine = 30.dp, betweenPeople = 14.dp,
    ),
}

/** The colours are always the time's own, in the dark theme too. Text has one size, whatever the system's is. */
@Composable
internal fun ShareCardPicture(card: ShareCard, sizes: ShareCardSizes, modifier: Modifier = Modifier) {
    val colors = remember(card.minuteOfDay) { lightColors(marigold(card.minuteOfDay)) }
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f)) {
        val textStyle = twilightTextStyle(sizes.text, FontWeight.Medium).copy(color = colors.text)
        Column(
            modifier
                .width(sizes.width)
                .heightIn(min = sizes.height)
                .background(colors.background)
                .padding(sizes.inside)
        ) {
            BasicText(card.date, style = textStyle, softWrap = false)
            Row(Modifier.padding(vertical = sizes.aroundTime)) {
                // As on Today, where exactly 1 would count as none.
                val timeStyle = twilightTextStyle(sizes.time, letterSpacing = -0.045, lineHeight = 1.01)
                BasicText(card.time.digits, style = timeStyle.copy(color = colors.text), softWrap = false)
                card.time.half?.let {
                    BasicText(
                        text = it.label,
                        modifier = Modifier.padding(start = 8.dp, top = sizes.halfTop),
                        style = twilightTextStyle(sizes.half, FontWeight.Medium).copy(color = colors.text),
                        softWrap = false,
                    )
                }
            }
            BasicText(card.city, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(
                Modifier
                    .padding(top = sizes.aboveLine, bottom = sizes.belowLine)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.text.copy(alpha = 0.7f))
            )
            Column(verticalArrangement = Arrangement.spacedBy(sizes.betweenPeople)) {
                card.people.forEach { person ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BasicText(
                            text = person.label,
                            modifier = Modifier.weight(1f),
                            style = textStyle,
                            // A long name leaves room for the city, which says whose time it is.
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(person.timeText(sizes), style = textStyle, softWrap = false)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            card.summary?.let {
                BasicText(it, Modifier.padding(top = sizes.belowLine), style = textStyle, softWrap = false)
            }
        }
    }
}

/** "Tue 11:30 pm", with a smaller "pm". */
private fun ShareCard.Person.timeText(sizes: ShareCardSizes) = buildAnnotatedString {
    weekday?.let { append("$it ") }
    append(time.digits)
    time.half?.let { half ->
        withStyle(SpanStyle(fontSize = sizes.smallHalf.sp)) { append(" ${half.label}") }
    }
}

/**
 * The card as it's sent, which is drawn into the layer this gives and not on the screen.
 * [GraphicsLayer.toImageBitmap] makes a picture of it.
 */
@Composable
internal fun rememberCardToSend(card: ShareCard): GraphicsLayer {
    val picture = rememberGraphicsLayer()
    CompositionLocalProvider(LocalDensity provides Density(PIXELS_PER_DP)) {
        ShareCardPicture(
            card = card,
            sizes = ShareCardSizes.AsSent,
            modifier = Modifier
                .clearAndSetSemantics {}
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    layout(0, 0) { placeable.place(0, 0) }
                }
                .drawWithContent {
                    val content = this
                    picture.record { content.drawContent() }
                },
        )
    }
    return picture
}
