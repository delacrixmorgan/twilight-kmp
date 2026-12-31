@file:OptIn(ExperimentalCoroutinesApi::class)

package com.delacrixmorgan.twilight.android.widget

import com.delacrixmorgan.twilight.android.widget.WidgetPeopleAction.OnDone
import com.delacrixmorgan.twilight.android.widget.WidgetPeopleAction.OnPersonClick
import data.location.model.Location
import data.preferences.model.LocationFormatPreference
import fakes.FakeLocations
import fakes.FakePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val WIDGET = 7

class WidgetPeopleViewModelTest {

    private val people = listOf("Mum" to "Australia/Melbourne", "Aya" to "Asia/Tokyo", "Theo" to "America/New_York")
        .map { (name, zone) -> Location(id = name, name = name, regionName = zone.substringAfter('/'), zoneId = zone) }
    private val locations = FakeLocations(*people.toTypedArray())
    private val picked = FakePicked()
    private var format = LocationFormatPreference.Person
    private lateinit var viewModel: WidgetPeopleViewModel
    private val state get() = viewModel.uiState.value
    private val ticked get() = state.people.filter { it.isChosen }.map { it.id }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun pickerTest(kind: WidgetKind, block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        viewModel = WidgetPeopleViewModel(WIDGET, kind, picked, locations, FakePreferences(locationFormat = format))
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        block()
    }

    private fun click(id: String) = viewModel.onAction(OnPersonClick(id))

    @Test
    fun `Given a new widget When it opens Then everybody is there and nobody is ticked`() = pickerTest(WidgetKind.Wide) {
        assertTrue(state.isLoaded)
        assertEquals(listOf("Mum", "Aya", "Theo"), state.people.map { it.label })
        assertEquals(emptyList(), ticked)
    }

    @Test
    fun `Given cities in Settings When it opens Then people go by their city`() {
        format = LocationFormatPreference.Place
        pickerTest(WidgetKind.Wide) { assertEquals("Tokyo" to "Aya", state.people[1].let { it.label to it.beside }) }
    }

    @Test
    fun `Given room for two When two are ticked Then a third has to wait`() = pickerTest(WidgetKind.Wide) {
        click("Mum")
        assertFalse(state.isFull)
        click("Theo")
        assertTrue(state.isFull)
        click("Aya")
        assertEquals(listOf("Mum", "Theo"), ticked)
        click("Mum")
        click("Aya")
        assertEquals(listOf("Aya", "Theo"), ticked)
    }

    @Test
    fun `Given room for one When someone else is tapped Then the tick moves there`() = pickerTest(WidgetKind.Small) {
        click("Mum")
        assertFalse(state.isFull)
        click("Theo")
        assertEquals(listOf("Theo"), ticked)
        click("Theo")
        assertEquals(emptyList(), ticked)
    }

    @Test
    fun `Given ticks When done Then they are saved for this widget before it closes`() = pickerTest(WidgetKind.Large) {
        click("Aya")
        assertEquals(emptyMap(), picked.saved)
        viewModel.onAction(OnDone)
        assertEquals(mapOf(WIDGET to setOf("Aya")), picked.saved)
        assertTrue(state.isSaved)
    }

    @Test
    fun `Given someone picked who was removed When it opens Then they take up no room`() {
        picked.saved[WIDGET] = setOf("Aya", "Gone")
        pickerTest(WidgetKind.Wide) {
            assertFalse(state.isFull)
            click("Mum")
            viewModel.onAction(OnDone)
            assertEquals(setOf("Aya", "Mum"), picked.saved[WIDGET])
        }
    }

    private class FakePicked : PickedForWidget {
        val saved = mutableMapOf<Int, Set<String>>()
        override fun kindOf(widgetId: Int) = error("Not used in tests")
        override suspend fun get(widgetId: Int) = saved[widgetId].orEmpty()
        override suspend fun save(widgetId: Int, people: Set<String>) {
            saved[widgetId] = people
        }
    }
}
