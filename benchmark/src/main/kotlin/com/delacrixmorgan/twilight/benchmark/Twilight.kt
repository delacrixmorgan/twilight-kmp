package com.delacrixmorgan.twilight.benchmark

import android.graphics.Point
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

const val TWILIGHT = "com.delacrixmorgan.twilight.android"

private const val WAIT_MILLIS = 5_000L

/** As many as fit on a phone, in cities whose names aren't found in another's. */
private val Cities = listOf("Kuala Lumpur", "Tokyo", "Lisbon", "New York", "Melbourne")

/** An empty list is quicker to draw than anyone's real one, so there have to be people to measure. */
fun addPeople() {
    val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    device.executeShellCommand("am start -W -n $TWILIGHT/.MainActivity")
    device.find(By.desc("Move time"))
    Cities.forEach { city ->
        if (!device.hasObject(By.descStartsWith(city))) device.addPerson(city)
    }
}

private fun UiDevice.addPerson(city: String) {
    // It's a button with words until there's someone, and an icon after that.
    find(By.desc("Add someone").takeIf { hasObject(it) } ?: By.text("Add someone")).click()
    find(By.text("City, country or UTC+8"))
    findObjects(By.clazz("android.widget.EditText")).last().text = city
    // The first is what was typed, the second is the city in the list.
    waitUntil { findObjects(By.text(city)).size > 1 }
    findObjects(By.text(city)).last().click()
    find(By.text("Add")).click()
    find(By.descStartsWith(city))
}

fun MacrobenchmarkScope.ruler(): UiObject2 = device.find(By.desc("Move time"))

/** Back an hour or two and forward again, then a fling. */
fun MacrobenchmarkScope.dragRuler() {
    val bounds = ruler().visibleBounds
    val x = bounds.right - bounds.width() / 4
    val top = Point(x, bounds.top + bounds.height() / 4)
    val bottom = Point(x, bounds.bottom - bounds.height() / 4)
    device.swipe(arrayOf(top, bottom, top), DRAG_STEPS)
    device.waitForIdle()
    device.swipe(bottom.x, bottom.y, top.x, top.y, FLING_STEPS)
    device.waitForIdle()
}

/** Each step takes about 5 ms. */
private const val DRAG_STEPS = 100
private const val FLING_STEPS = 8

fun UiDevice.find(selector: BySelector): UiObject2 =
    checkNotNull(wait(Until.findObject(selector), WAIT_MILLIS)) { "Not on screen: $selector" }

private fun UiDevice.waitUntil(condition: () -> Boolean) {
    check(wait({ condition() }, WAIT_MILLIS) == true) { "Still waiting on $currentPackageName" }
}
