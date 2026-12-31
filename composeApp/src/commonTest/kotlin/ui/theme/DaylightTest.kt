package ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DaylightTest {

    private val everyMinute = 0 until 24 * 60
    private val bothThemes = everyMinute.flatMap { listOf(lightColors(marigold(it)), darkColors(it)) }

    @Test
    fun `Given the minute of a stop When Marigold is read Then it is that stop's colour`() {
        val stops = mapOf(
            0 to 0xFF1D2340, 300 to 0xFF1D2340, 360 to 0xFF2A2F4C, 375 to 0xFFD98A72, 435 to 0xFFF3B184,
            540 to 0xFFF8D795, 720 to 0xFFF5CF5F, 930 to 0xFFF5CA58, 1050 to 0xFFF3A850, 1125 to 0xFFEA8554,
            1245 to 0xFFD6705A, 1260 to 0xFF2A2F4C, 1380 to 0xFF1D2340, 1439 to 0xFF1D2340,
        )
        stops.forEach { (minute, color) -> assertEquals(Color(color), marigold(minute), "At $minute") }
    }

    @Test
    fun `Given the minute of a stop When the dark accent is read Then it is that stop's colour`() {
        val stops = mapOf(
            0 to 0xFF969DCC, 360 to 0xFF969DCC, 375 to 0xFFEFA58A, 435 to 0xFFF3B184, 540 to 0xFFF8D795,
            720 to 0xFFF5CF5F, 930 to 0xFFF5CA58, 1050 to 0xFFF3A850, 1125 to 0xFFEF9063, 1245 to 0xFFE58372,
            1260 to 0xFF969DCC, 1439 to 0xFF969DCC,
        )
        stops.forEach { (minute, color) -> assertEquals(Color(color), darkAccent(minute), "At $minute") }
    }

    @Test
    fun `Given a time halfway between two stops When read Then red green and blue are each halfway`() {
        // 10:30, between F8D795 and F5CF5F. Compose's lerp gives another colour.
        assertEquals(Color(red = 0xF7, green = 0xD3, blue = 0x7A), marigold(630))
        // 16:30, between F5CA58 and F3A850.
        assertEquals(Color(red = 0xF4, green = 0xB9, blue = 0x54), darkAccent(990))
    }

    @Test
    fun `Given a minute outside the day When read Then it fails`() {
        assertFailsWith<IllegalArgumentException> { marigold(-1) }
        assertFailsWith<IllegalArgumentException> { darkAccent(1440) }
    }

    @Test
    fun `Given every minute and both themes When text sits on the background or a button Then it is readable`() {
        bothThemes.forEach {
            assertAtLeast(4.5f, contrast(it.text, it.background), it)
            assertAtLeast(4.5f, contrast(it.accent, it.background), it)
            assertAtLeast(4.5f, contrast(it.buttonLabel, it.button), it)
        }
    }

    @Test
    fun `Given every minute and both themes When text is faded Then it reaches its contrast`() {
        for (colors in bothThemes) for (faded in Faded.entries) {
            val opacity = faded.opacity(colors.text, colors.background)
            val seen = mixChannels(colors.background, colors.text, opacity)
            assertAtLeast(faded.mustReach, contrast(seen, colors.background), "$faded on $colors")
            assertTrue(opacity in faded.startsAt..1f, "$faded at $opacity on $colors")
        }
    }

    @Test
    fun `Given a background with contrast to spare When text is faded Then it keeps its starting opacity`() {
        val dark = darkColors(780)
        Faded.entries.forEach { assertEquals(it.startsAt, it.opacity(dark.text, dark.background), "$it") }
    }

    @Test
    fun `Given the light theme When the sky changes over Then pure black or white is needed for minutes only`() {
        val pure = everyMinute.count { textColorOn(marigold(it)) in listOf(Color.Black, Color.White) }
        assertTrue(pure in 1..10, "$pure minutes")
    }

    @Test
    fun `Given the time of day When asked about the bars Then icons are dark by day in the light theme only`() {
        assertTrue(lightColors(marigold(13 * 60)).hasDarkText)
        assertTrue(!lightColors(marigold(23 * 60)).hasDarkText)
        assertTrue(!darkColors(13 * 60).hasDarkText)
        assertTrue(!darkColors(23 * 60).hasDarkText)
    }

    @Test
    fun `Given every minute and both themes When Material uses the colours Then its text is readable`() {
        bothThemes.forEach { colors ->
            with(colors.toColorScheme()) {
                val pairs = listOf(
                    onPrimary to primary,
                    onPrimaryContainer to primaryContainer,
                    onSecondaryContainer to secondaryContainer,
                    onBackground to background,
                    onSurface to surface,
                    onSurfaceVariant to surface,
                    onSurface to surfaceContainerHigh,
                    onSurfaceVariant to surfaceContainerHighest,
                    error to surfaceContainerHigh,
                    primary to surfaceContainerHigh,
                    inverseOnSurface to inverseSurface,
                )
                pairs.forEachIndexed { index, (text, behind) ->
                    assertAtLeast(4.5f, contrast(text, behind), "Pair $index of $colors")
                }
            }
        }
    }

    private fun assertAtLeast(expected: Float, actual: Float, message: Any) =
        assertTrue(actual >= expected, "$actual is under $expected: $message")

    @Test
    fun `Given a widget When coral turns navy or back Then it is never between the two`() {
        assertEquals(marigold(1245), marigold(widgetMinute(1259)))
        assertEquals(1260, widgetMinute(1260))
        assertEquals(marigold(360), marigold(widgetMinute(374)))
        assertEquals(375, widgetMinute(375))
        assertEquals(785, widgetMinute(785))
    }
}
