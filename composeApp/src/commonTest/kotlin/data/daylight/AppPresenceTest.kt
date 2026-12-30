package data.daylight

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class AppPresenceTest {

    private var time = now
    private val presence = AppPresence(object : Clock {
        override fun now() = time
    })

    private fun away(duration: Duration): Int {
        presence.onHidden()
        time += duration
        presence.onShown()
        return presence.longAbsences.value
    }

    @Test
    fun `Given 4 minutes away When back Then it was not long`() = assertEquals(0, away(4.minutes))

    @Test
    fun `Given 5 minutes away When back Then it was long`() = assertEquals(1, away(5.minutes))

    @Test
    fun `Given two short absences When added up to 5 minutes Then neither was long`() {
        away(3.minutes)
        assertEquals(0, away(3.minutes))
    }

    @Test
    fun `Given the app just opened When shown Then it was not away`() {
        presence.onShown()
        assertEquals(0, presence.longAbsences.value)
    }
}
