package data.daylight

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SharedAwakeTest {

    private fun shared(vararg others: Schedule, from: Instant = now, yours: Schedule = you) =
        sharedAwake(listOf(yours) + others, from)

    private fun schedule(zoneId: String, wake: String = "7:00", sleep: String = "23:00") =
        Schedule(TimeZone.of(zoneId), hours(wake, sleep))

    private fun stretch(start: String, end: String, zone: TimeZone = kualaLumpur) =
        Stretch(at(start, zone), at(end, zone))

    @Test
    fun `Given one person behind you When both have usual hours Then it is their morning to your night`() {
        // Amsterdam is 7 hours behind in winter.
        assertEquals(
            listOf(
                stretch("2026-12-28T14:00", "2026-12-28T23:00"),
                stretch("2026-12-29T14:00", "2026-12-29T23:00"),
                stretch("2026-12-30T14:00", "2026-12-30T23:00"),
                stretch("2026-12-31T14:00", "2026-12-31T23:00"),
            ),
            shared(schedule("Europe/Amsterdam")),
        )
    }

    @Test
    fun `Given several people When shared Then only the time that suits all of them is left`() {
        // Melbourne goes to bed at 20:00 your time and London gets up at 15:00.
        val stretches = shared(schedule("Australia/Melbourne"), schedule("Europe/London"))
        assertTrue(stretch("2026-12-29T15:00", "2026-12-29T20:00") in stretches)
        assertEquals(4, stretches.size)
    }

    @Test
    fun `Given a half hour offset When shared Then it starts on the half hour`() {
        assertTrue(stretch("2026-12-29T09:30", "2026-12-29T23:00") in shared(schedule("Asia/Kolkata")))
        assertTrue(stretch("2026-12-29T09:15", "2026-12-29T23:00") in shared(schedule("Asia/Kathmandu")))
    }

    @Test
    fun `Given people either side of the date line When shared Then only real moments count`() {
        // Both read 18:05, a day apart, so they share every waking hour.
        val apia = schedule("Pacific/Apia")
        val pagoPago = schedule("Pacific/Pago_Pago")
        assertEquals(24.hours, at("2026-12-30T07:00", pagoPago.zone) - at("2026-12-30T07:00", apia.zone))
        assertTrue(
            stretch("2026-12-29T07:00", "2026-12-29T23:00", pagoPago.zone) in shared(pagoPago, yours = apia)
        )
    }

    @Test
    fun `Given hours past midnight When shared Then the stretch runs past midnight`() {
        val nightOwl = Schedule(kualaLumpur, hours("10:00", "2:00"))
        // Amsterdam sleeps at 6:00 your time.
        assertTrue(
            stretch("2026-12-29T14:00", "2026-12-30T02:00") in shared(schedule("Europe/Amsterdam"), yours = nightOwl)
        )
        // One minute past midnight, the stretch that began yesterday is still the one in progress.
        val afterMidnight = at("2026-12-30T00:01")
        val stretches = shared(schedule("Europe/Amsterdam"), from = afterMidnight, yours = nightOwl)
        assertEquals(stretch("2026-12-29T14:00", "2026-12-30T02:00"), nextShared(stretches, afterMidnight)?.stretch)
    }

    @Test
    fun `Given two overlaps in one day When shared Then both are kept`() {
        val dayWorker = Schedule(kualaLumpur, hours("7:00", "23:00"))
        val nightWorker = Schedule(kualaLumpur, hours("20:00", "10:00"))
        val onTuesday = shared(nightWorker, yours = dayWorker)
            .filter { it.start >= at("2026-12-29T00:00") && it.start < at("2026-12-30T00:00") }
        assertEquals(
            listOf(
                stretch("2026-12-29T07:00", "2026-12-29T10:00"),
                stretch("2026-12-29T20:00", "2026-12-29T23:00"),
            ),
            onTuesday,
        )
    }

    /** Amsterdam skips from 2:00 to 3:00 on 28 March 2027, so its morning comes an hour earlier for you. */
    @Test
    fun `Given their clocks change When shared Then it moves by an hour for you`() {
        val stretches = shared(schedule("Europe/Amsterdam"), from = at("2027-03-27T12:00"))
        assertTrue(stretch("2027-03-27T14:00", "2027-03-27T23:00") in stretches)
        assertTrue(stretch("2027-03-28T13:00", "2027-03-28T23:00") in stretches)
    }

    /** Somebody up through the change has a day of 15 or 17 hours, not 16. */
    @Test
    fun `Given your clocks change while awake When shared Then the stretch is as long as it really is`() {
        fun lengthOn(day: String, nextDay: String): Any {
            val nightShift = Schedule(amsterdam, hours("20:00", "12:00"))
            val stretch = shared(Schedule(kualaLumpur, hours("0:00", "0:00")), from = at("${day}T21:00", amsterdam), yours = nightShift)
                .first { it.start == at("${day}T20:00", amsterdam) }
            assertEquals(at("${nextDay}T12:00", amsterdam), stretch.end)
            return stretch.end - stretch.start
        }
        assertEquals(16.hours, lengthOn("2027-03-20", "2027-03-21"))
        assertEquals(15.hours, lengthOn("2027-03-27", "2027-03-28"))
        assertEquals(17.hours, lengthOn("2027-10-30", "2027-10-31"))
    }

    @Test
    fun `Given hours that fall in the missing hour When the clocks change Then the stretches stay in order`() {
        listOf(hours("2:30", "2:15"), hours("3:00", "2:59"), hours("2:10", "2:50")).forEach { hours ->
            val stretches = Schedule(amsterdam, hours)
                .awakeStretches(at("2027-03-26T12:00", amsterdam), at("2027-03-30T12:00", amsterdam))
            assertTrue(stretches.all { it.start < it.end }, "$hours")
            assertTrue(stretches.zipWithNext().all { (a, b) -> a.end < b.start }, "$hours")
        }
    }

    @Test
    fun `Given hours that never meet When shared Then there is nothing to offer`() {
        val stretches = shared(Schedule(kualaLumpur, hours("23:00", "7:00")))
        assertEquals(emptyList(), stretches)
        assertNull(nextShared(stretches, now))
    }

    @Test
    fun `Given everyone is awake around the clock When shared Then it has no end`() {
        val always = Schedule(amsterdam, hours("0:00", "0:00"))
        assertEquals(listOf(Stretch.Endless), shared(always, yours = always))
        // With you asleep at night, your own hours are what's left.
        assertTrue(stretch("2026-12-29T07:00", "2026-12-29T23:00") in shared(always))
    }

    @Test
    fun `Given nobody When shared Then there are no stretches`() {
        assertEquals(emptyList(), sharedAwake(emptyList(), now))
    }

    @Test
    fun `Given a stretch in progress When asked for the next Then it is that one`() {
        val moment = at("2026-12-29T15:00")
        val next = nextShared(shared(schedule("Europe/Amsterdam"), from = moment), moment)
        assertEquals(NextShared(stretch("2026-12-29T14:00", "2026-12-29T23:00"), landing = moment), next)
    }

    @Test
    fun `Given today's has ended When asked for the next Then it is tomorrow's`() {
        val moment = at("2026-12-29T23:00")
        val next = nextShared(shared(schedule("Europe/Amsterdam"), from = moment), moment)
        assertEquals(stretch("2026-12-30T14:00", "2026-12-30T23:00"), next?.stretch)
    }

    @Test
    fun `Given the next is more than a day away When asked Then there is none`() {
        val farOff = listOf(Stretch(now + 1.days + 1.minutes, now + 2.days))
        assertNull(nextShared(farOff, now))
        assertNotNull(nextShared(farOff, now + 1.minutes))
    }

    @Test
    fun `Given a coming stretch When tapped Then it lands on a sensible quarter hour`() {
        fun landing(start: String, end: String) =
            nextShared(listOf(stretch("2026-12-29T$start", "2026-12-29T$end")), now)?.landing
        // An hour in, once it's two hours or longer.
        assertEquals(at("2026-12-29T15:00"), landing("14:00", "23:00"))
        assertEquals(at("2026-12-29T15:00"), landing("14:00", "16:00"))
        assertEquals(at("2026-12-29T15:15"), landing("14:10", "18:00"))
        // Otherwise the middle.
        assertEquals(at("2026-12-29T20:00"), landing("19:30", "20:30"))
        assertEquals(at("2026-12-29T19:45"), landing("19:30", "20:15"))
        // Never outside it, even when it's shorter than a quarter hour.
        assertEquals(at("2026-12-29T19:45"), landing("19:45", "20:00"))
        assertEquals(at("2026-12-29T19:37"), landing("19:31", "19:44"))
        assertEquals(at("2026-12-29T19:31"), landing("19:31", "19:32"))
    }
}
