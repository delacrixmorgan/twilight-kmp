import platform.Foundation.NSLocale
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceClockTest {
    @Test
    fun `Given a locale When asked for its clock Then it is the one used there`() {
        val expected = mapOf(
            "en_US" to false,
            "ar_EG" to false,
            "zh_TW" to false,
            "en_GB" to true,
            "de_DE" to true,
            "fr_CA" to true,
            "ja_JP" to true,
        )
        assertEquals(expected, expected.mapValues { (id) -> NSLocale(id).is24Hour() })
    }
}
