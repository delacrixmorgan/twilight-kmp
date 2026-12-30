package ui.component

import data.daylight.AwakeHours
import data.daylight.HalfOfDay
import data.daylight.TimeText
import data.daylight.hours
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AwakeBarMathTest {

    private fun AwakeHours.drag(end: AwakeEnd, to: String) = dragged(end, shareOf(to))

    /** Where a time is on the bar. 3:00 is its start. */
    private fun shareOf(time: String) = hours(time, "12:00").share(AwakeEnd.WakesUp)

    @Test
    fun `Given a day When placed on the bar Then it runs from 3 to 3`() {
        assertEquals(0f, hours("3:00", "3:00").share(AwakeEnd.WakesUp))
        assertEquals(1f, hours("3:00", "3:00").share(AwakeEnd.GoesToSleep))
        assertEquals(0.5f, hours("15:00", "23:00").share(AwakeEnd.WakesUp))
        assertEquals(listOf(180, 900, 179), listOf(0f, 0.5f, 0.9999f).map(::minuteOfDayAt))
    }

    @Test
    fun `Given awake hours When drawn Then they are one part unless they pass 3 at night`() {
        assertEquals(1, hours("7:00", "23:00").awakeShares().size)
        assertEquals(1, hours("10:00", "2:00").awakeShares().size)
        assertEquals(1, hours("10:00", "3:00").awakeShares().size)
        assertEquals(listOf(0f..1f), hours("10:00", "10:00").awakeShares())
        val night = hours("20:00", "9:00")
        assertEquals(listOf(0f..shareOf("9:00"), shareOf("20:00")..1f), night.awakeShares())
    }

    @Test
    fun `Given an end When dragged Then it goes to the nearest quarter of an hour`() {
        val day = hours("7:00", "23:00")
        assertEquals(hours("6:30", "23:00"), day.drag(AwakeEnd.WakesUp, "6:34"))
        assertEquals(hours("6:45", "23:00"), day.drag(AwakeEnd.WakesUp, "6:40"))
        assertEquals(hours("7:00", "0:30"), day.drag(AwakeEnd.GoesToSleep, "0:29"))
    }

    @Test
    fun `Given an end When dragged too far Then it stops before the other and at the edge`() {
        val day = hours("7:00", "23:00")
        assertEquals(hours("22:45", "23:00"), day.drag(AwakeEnd.WakesUp, "23:30"))
        assertEquals(hours("7:00", "7:15"), day.drag(AwakeEnd.GoesToSleep, "5:00"))
        assertEquals(hours("3:00", "23:00"), day.dragged(AwakeEnd.WakesUp, -1f))
        assertEquals(hours("7:00", "3:00"), day.dragged(AwakeEnd.GoesToSleep, 2f))
        assertEquals(hours("6:30", "6:52"), hours("6:00", "6:52").drag(AwakeEnd.WakesUp, "10:00"))
    }

    @Test
    fun `Given a night shift When dragged Then neither end jumps to the other side`() {
        val night = hours("20:00", "9:00")
        assertEquals(hours("9:15", "9:00"), night.dragged(AwakeEnd.WakesUp, 0f))
        assertEquals(hours("2:45", "9:00"), night.dragged(AwakeEnd.WakesUp, 1f))
        assertEquals(hours("20:00", "3:15"), night.dragged(AwakeEnd.GoesToSleep, 0f))
        assertEquals(hours("20:00", "19:45"), night.dragged(AwakeEnd.GoesToSleep, 1f))
    }

    @Test
    fun `Given a touch When near an end Then that one is meant`() {
        val day = hours("7:00", "23:00")
        assertEquals(AwakeEnd.WakesUp, day.endNear(shareOf("7:30"), reach = 0.05f))
        assertEquals(AwakeEnd.GoesToSleep, day.endNear(shareOf("22:30"), reach = 0.05f))
        assertNull(day.endNear(shareOf("15:00"), reach = 0.05f))
    }

    @Test
    fun `Given a time being typed When finished Then it counts if it is one`() {
        val typed = TypedAwakeHours()
        val day = hours("7:00", "23:00")

        typed[AwakeEnd.WakesUp].start(TimeText("7:00", null))
        assertEquals(day, typed.finish(day), "Left as it was")

        typed[AwakeEnd.WakesUp].start(TimeText("7:00", null))
        typed[AwakeEnd.WakesUp].field?.edit { replace(0, length, "645") }
        assertEquals(hours("6:45", "23:00"), typed.finish(day))

        typed[AwakeEnd.GoesToSleep].start(TimeText("11:00", HalfOfDay.Pm))
        typed[AwakeEnd.GoesToSleep].switchHalf()
        assertEquals(hours("7:00", "11:00"), typed.finish(day))

        typed[AwakeEnd.GoesToSleep].start(TimeText("23:00", null))
        typed[AwakeEnd.GoesToSleep].field?.edit { replace(0, length, "late") }
        assertEquals(day, typed.finish(day), "Not a time")
    }

    @Test
    fun `Given the other time tapped When the first is left Then the second is still being typed`() {
        val typed = TypedAwakeHours()
        typed[AwakeEnd.WakesUp].start(TimeText("7:00", null))
        typed[AwakeEnd.GoesToSleep].start(TimeText("23:00", null))
        typed.finish(hours("7:00", "23:00"), AwakeEnd.WakesUp)
        assertEquals(true, typed[AwakeEnd.GoesToSleep].isTyping)
    }
}
