@file:OptIn(ExperimentalCoroutinesApi::class)

package ui.person

import androidx.lifecycle.SavedStateHandle
import data.daylight.AwakeHours
import data.daylight.hours
import data.daylight.kualaLumpur
import data.daylight.now
import data.daylight.person
import data.kairos.City
import data.kairos.CitySearch
import data.kairos.KairosRepository
import data.location.RemovedPerson
import data.location.model.Location
import data.preferences.DeviceClock
import fakes.FakeLocations
import fakes.FakePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

private val mum = person("Mum", "Australia/Melbourne", hours("6:30", "23:30"))
private val aya = person("Aya", "Asia/Tokyo")
private val melbourne = City("Melbourne", "Australia", "Australia/Melbourne")
private val penang = City("Penang", "Malaysia", "Asia/Kuala_Lumpur")

class PersonViewModelTest {

    private val locations = FakeLocations(aya, mum)
    private val people get() = locations.people.value
    private val removedPerson = RemovedPerson()
    private var savedState = SavedStateHandle()
    private lateinit var viewModel: PersonViewModel
    private val state get() = viewModel.uiState.value

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    /** The screen is open, at 13:05 in Kuala Lumpur. */
    private fun personTest(id: String? = null, block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        open(id)
        block()
    }

    private fun TestScope.open(id: String?) {
        viewModel = PersonViewModel(
            id = id,
            savedState = savedState,
            repository = locations,
            preferences = FakePreferences(),
            citySearch = CitySearch(KairosRepository()),
            removedPerson = removedPerson,
            deviceClock = DeviceClock { true },
            clock = object : Clock {
                override fun now() = now + currentTime.milliseconds
            },
            deviceZone = { kualaLumpur },
        )
        val opened = viewModel
        backgroundScope.launch { opened.uiState.collect {} }
        runCurrent()
    }

    private fun TestScope.act(vararg actions: PersonAction) {
        actions.forEach(viewModel::onAction)
        runCurrent()
    }

    @Test
    fun `Given someone new When it opens Then popular cities are listed and nothing can be saved`() = personTest {
        assertTrue(state.isLoaded)
        assertEquals("Add someone", state.title)
        assertEquals("Add", state.saveLabel)
        assertEquals("Tokyo", state.cities.first().name)
        assertFalse(state.cities.any { it.name == "Kuala Lumpur" })
        assertEquals(AwakeHours.Default, state.awakeHours)
        assertNull(state.removeLabel)
        assertFalse(state.canSave)
        assertFalse(state.isChanged)
    }

    @Test
    fun `Given only a city When added Then they go by it with the usual hours`() = personTest {
        act(PersonAction.OnCityPicked(melbourne))
        assertTrue(state.canSave)
        assertTrue(state.cities.isEmpty())
        act(PersonAction.OnSave)

        assertTrue(state.isDone)
        val added = people.last()
        assertEquals(Location(added.id, "", "Melbourne", "Australia/Melbourne", AwakeHours.Default), added)
        assertEquals("Melbourne", added.nameOrCity)
    }

    @Test
    fun `Given no city When adding Then nothing happens`() = personTest {
        act(PersonAction.OnNameChanged("Theo"), PersonAction.OnSave)
        assertEquals(listOf(aya, mum), people)
        assertFalse(state.isDone)
    }

    @Test
    fun `Given a double tap When adding Then they are added once`() = personTest {
        act(PersonAction.OnCityPicked(penang), PersonAction.OnNameChanged(" Theo "), PersonAction.OnSave, PersonAction.OnSave)
        assertEquals(3, people.size)
        assertEquals("Theo", people.last().name)
        assertEquals("Penang", people.last().regionName)
    }

    @Test
    fun `Given a query When typed Then the list follows and says when it is empty`() = personTest {
        act(PersonAction.OnQueryChanged("penang"))
        assertEquals(listOf(penang), state.cities)
        assertFalse(state.hasNoMatch)
        act(PersonAction.OnQueryChanged("zzzz"))
        assertTrue(state.hasNoMatch)
        act(PersonAction.OnCityPicked(penang))
        assertFalse(state.hasNoMatch)
    }

    @Test
    fun `Given a person When it opens Then everything about them is filled in`() = personTest(mum.id) {
        assertEquals("Mum", state.title)
        assertEquals("Mum", state.name)
        assertEquals("Melbourne", state.city?.name)
        assertEquals(mum.awakeHours, state.awakeHours)
        assertEquals("Save", state.saveLabel)
        assertEquals("Remove Mum", state.removeLabel)
        assertFalse(state.isChanged)
    }

    @Test
    fun `Given a person When edited Then only that changes`() = personTest(mum.id) {
        act(PersonAction.OnNameChanged("Mama"), PersonAction.OnHoursChanged(hours("7:07", "0:30")))
        assertTrue(state.isChanged)
        assertEquals("Mum", state.title, "As saved, so it doesn't change with every letter")
        act(PersonAction.OnSave)
        assertTrue(state.isDone)
        assertEquals(listOf(aya, mum.copy(name = "Mama", awakeHours = hours("7:07", "0:30"))), people)
    }

    /** The old version let people rename places. */
    @Test
    fun `Given a place with a name of its own When something else is edited Then it keeps that name`() = personTest {
        val sam = person("Sam", "Asia/Kuala_Lumpur").copy(regionName = "Grandma's house")
        locations.addLocation(sam)
        open(sam.id)
        assertEquals("Grandma's house", state.city?.name)
        act(PersonAction.OnNameChanged(""), PersonAction.OnSave)
        assertEquals(sam.copy(name = ""), people.last())
    }

    @Test
    fun `Given another city being chosen When going back Then they keep the one they had`() = personTest(mum.id) {
        act(PersonAction.OnChangeCity)
        assertNull(state.city)
        assertFalse(state.canSave)
        assertTrue(state.canKeepCity)
        assertNull(state.removeLabel, "The list needs the room")
        assertEquals("Tokyo", state.cities.first().name)
        act(PersonAction.OnSave)
        assertFalse(state.isDone)
        act(PersonAction.OnQueryChanged("lon"), PersonAction.OnKeepCity)
        assertEquals("Melbourne", state.city?.name)
        assertFalse(state.isChanged)
    }

    @Test
    fun `Given the same city picked again When compared Then nothing changed`() = personTest(mum.id) {
        act(PersonAction.OnChangeCity, PersonAction.OnCityPicked(melbourne))
        assertFalse(state.isChanged)
        act(PersonAction.OnCityPicked(penang))
        assertTrue(state.isChanged)
    }

    @Test
    fun `Given a person When removed Then they are gone with a copy to undo it`() = personTest(mum.id) {
        act(PersonAction.OnNameChanged("Mama"), PersonAction.OnRemove, PersonAction.OnRemove)
        assertTrue(state.isDone)
        assertEquals(listOf(aya), people)
        assertEquals(mum, removedPerson.person.value, "As saved, without what was being changed")
    }

    @Test
    fun `Given someone who is gone When opened by a link Then there is nothing to do here`() = personTest("nobody") {
        assertTrue(state.isDone)
        assertFalse(state.isLoaded)
    }

    @Test
    fun `Given half-typed input When the system closed the app Then it is all back`() = personTest {
        act(
            PersonAction.OnCityPicked(penang),
            PersonAction.OnNameChanged("Th"),
            PersonAction.OnHoursChanged(hours("10:00", "2:00")),
            PersonAction.OnChangeCity,
            PersonAction.OnQueryChanged("lond"),
        )
        // What Android keeps while the app isn't running.
        savedState = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any?>(it) })
        open(null)
        assertEquals("Th", state.name)
        assertEquals("lond", state.query)
        assertEquals("London", state.cities.first().name)
        assertEquals(hours("10:00", "2:00"), state.awakeHours)
        act(PersonAction.OnKeepCity)
        assertEquals(penang, state.city)
        assertTrue(state.isChanged)
    }

    @Test
    fun `Given a half-edited person When the system closed the app Then saving still changes them`() = personTest(mum.id) {
        act(PersonAction.OnNameChanged("Mama"))
        open(mum.id)
        assertEquals("Mama", state.name)
        assertTrue(state.isChanged)
        act(PersonAction.OnSave)
        assertEquals(listOf(aya, mum.copy(name = "Mama")), people)
    }
}
