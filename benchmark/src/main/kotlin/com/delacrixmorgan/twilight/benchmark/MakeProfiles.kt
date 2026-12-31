package com.delacrixmorgan.twilight.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Writes down which code the app needs early on, so phones can compile it before it's asked for.
 * Run it with `./gradlew :composeApp:generateBaselineProfile`.
 */
@RunWith(AndroidJUnit4::class)
class MakeProfiles {
    @get:Rule
    val rule = BaselineProfileRule()

    @Before
    fun people() = addPeople()

    @Test
    fun opening() = rule.collect(TWILIGHT, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        ruler()
    }

    @Test
    fun goingRound() = rule.collect(TWILIGHT) {
        pressHome()
        startActivityAndWait()
        dragRuler()
        device.find(By.text("Back to now")).click()

        device.find(By.text("Everyone")).click()
        device.find(By.text("Done")).click()

        device.find(By.descStartsWith("Tokyo")).click()
        device.find(By.text("Usually awake"))
        device.pressBack()

        device.find(By.desc("Settings")).click()
        device.find(By.text("You’re usually awake"))
        device.pressBack()

        device.find(By.desc("Share this time")).click()
        device.find(By.text("Share picture"))
        device.pressBack()
        ruler()
    }
}
