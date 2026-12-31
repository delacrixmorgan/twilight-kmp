package com.delacrixmorgan.twilight.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * How long the app takes to open, and whether the ruler keeps up with a finger. Each is measured
 * without the profiles, as after a sideload, and with them, as after an install from the Play Store.
 *
 * Only a real phone gives numbers to go by.
 */
@RunWith(AndroidJUnit4::class)
class SpeedTest {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Before
    fun people() = addPeople()

    @Test
    fun openWithoutProfiles() = open(CompilationMode.None())

    @Test
    fun openWithProfiles() = open(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test
    fun dragWithoutProfiles() = drag(CompilationMode.None())

    @Test
    fun dragWithProfiles() = drag(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun open(compilation: CompilationMode) = rule.measureRepeated(
        packageName = TWILIGHT,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilation,
        startupMode = StartupMode.COLD,
        iterations = 10,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }

    private fun drag(compilation: CompilationMode) = rule.measureRepeated(
        packageName = TWILIGHT,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compilation,
        startupMode = StartupMode.WARM,
        iterations = 5,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            ruler()
        },
    ) {
        dragRuler()
    }
}
