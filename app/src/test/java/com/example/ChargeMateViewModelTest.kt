package com.example

import com.example.ui.viewmodel.DriverViewModel
import com.example.ui.viewmodel.HostViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChargeMateViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var hostViewModel: HostViewModel
    private lateinit var driverViewModel: DriverViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        hostViewModel = HostViewModel()
        driverViewModel = DriverViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testHostViewModel_addAndRetrieveChargingStation() = runTest {
        // Initially wait for current flow state or register
        val initialStationsCount = hostViewModel.hostStations.value.size

        // Add charging station
        hostViewModel.addChargingStation(
            name = "Test Super Charger",
            address = "123 Solar Way, Sunnyvale",
            pricePerHour = 4.25
        )

        // Force coroutine scheduler pipeline to run if flow transformations are used
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedStations = hostViewModel.hostStations.value
        assertEquals(initialStationsCount + 1, updatedStations.size)

        val addedStation = updatedStations.find { it.stationName == "Test Super Charger" }
        assertNotNull(addedStation)
        assertEquals(4.25, addedStation!!.pricePerHour, 0.001)
        assertEquals("123 Solar Way, Sunnyvale", addedStation.address)
    }

    @Test
    fun testHostViewModel_updateStationPrice() = runTest {
        // Assert on the host view model stations
        hostViewModel.addChargingStation(
            name = "Adjustable Charger",
            address = "Price Street",
            pricePerHour = 2.00
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val station = hostViewModel.hostStations.value.first { it.stationName == "Adjustable Charger" }
        
        // Update price
        hostViewModel.updateStationPrice(station.id, 5.50)
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedStation = hostViewModel.hostStations.value.first { it.id == station.id }
        assertEquals(5.50, updatedStation.pricePerHour, 0.001)
    }

    @Test
    fun testDriverViewModel_getAvailableStations() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val available = driverViewModel.availableStations.value
        
        // There should be some mock available stations loaded by default
        assertTrue(available.isNotEmpty())
        
        // Verify all elements are available status
        assertTrue(available.all { it.isAvailable })
    }

    @Test
    fun testDriverViewModel_getStationById() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val available = driverViewModel.availableStations.value
        assertTrue(available.isNotEmpty())

        val targetId = available.first().id
        val fetched = driverViewModel.getStationById(targetId)
        
        assertNotNull(fetched)
        assertEquals(targetId, fetched!!.id)
        
        // Verify flow state updated
        assertEquals(targetId, driverViewModel.selectedStation.value?.id)
    }

    @Test
    fun testDriverViewModel_calculateChargingAmount() {
        val amount = driverViewModel.calculateAmount(3.5, 4.0)
        assertEquals(14.0, amount, 0.001)
    }

    @Test
    fun testDriverViewModel_createBooking() = runTest {
        val booking = driverViewModel.createBooking(
            stationId = "station_abc",
            driverId = "driver_john",
            hours = 2.5,
            price = 3.0
        )

        assertNotNull(booking)
        assertEquals("station_abc", booking.stationId)
        assertEquals("driver_john", booking.driverId)
        assertEquals(2.5, booking.selectedHours, 0.001)
        assertEquals(3.0, booking.pricePerHour, 0.001)
        assertEquals(7.5, booking.totalAmount, 0.001)
    }
}
