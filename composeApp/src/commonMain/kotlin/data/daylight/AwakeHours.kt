package data.daylight

import kotlinx.datetime.LocalTime

/**
 * When someone is usually awake, in minutes of their own day (0 to 1439).
 *
 * Going to sleep earlier than waking up means staying up past midnight. The same minute twice means
 * they're awake around the clock.
 */
data class AwakeHours(val wakeMinute: Int, val sleepMinute: Int) {
    val isAroundTheClock get() = wakeMinute == sleepMinute
    val wakesUp: LocalTime get() = LocalTime.fromSecondOfDay(wakeMinute * 60)
    val goesToSleep: LocalTime get() = LocalTime.fromSecondOfDay(sleepMinute * 60)

    companion object {
        /** 7:00 to 23:00. The SQL table has the same defaults. */
        val Default = AwakeHours(wakeMinute = 7 * 60, sleepMinute = 23 * 60)
    }
}
