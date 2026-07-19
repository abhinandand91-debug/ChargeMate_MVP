package com.example

import com.example.ui.viewmodel.ChargeMateViewModel
import com.example.ui.viewmodel.ChargeMateRole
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import android.app.Application

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChargeMateViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: ChargeMateViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val app = ApplicationProvider.getApplicationContext<Application>()
        viewModel = ChargeMateViewModel(app)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testViewModel_addAndRetrieveChargingStation() = runTest {
        // Collect collector job runs asynchronously in viewModel scope, let's trigger it
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.activeRepository.seedServerData()
        testDispatcher.scheduler.advanceUntilIdle()

        val initialStationsCount = viewModel.stations.value.size

        // Add charging station
        viewModel.addStation(
            name = "Test Super Charger",
            address = "123 Solar Way, Sunnyvale",
            pricePerKwh = 4.25
        )

        testDispatcher.scheduler.advanceUntilIdle()

        val updatedStations = viewModel.stations.value
        assertEquals(initialStationsCount + 1, updatedStations.size)

        val addedStation = updatedStations.find { it.stationName == "Test Super Charger" }
        assertNotNull(addedStation)
        assertEquals(4.25, addedStation!!.pricePerKwh, 0.001)
        assertEquals("123 Solar Way, Sunnyvale", addedStation.address)
    }

    @Test
    fun testViewModel_updateStationPrice() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addStation(
            name = "Adjustable Charger",
            address = "Price Street",
            pricePerKwh = 2.00
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val station = viewModel.stations.value.first { it.stationName == "Adjustable Charger" }
        
        // Update price
        viewModel.updatePricePerKwh(station.id, 5.50)
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedStation = viewModel.stations.value.first { it.id == station.id }
        assertEquals(5.50, updatedStation.pricePerKwh, 0.001)
    }

    @Test
    fun testViewModel_createBooking() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.createBooking(
            stationId = "station_abc",
            driverId = "driver_john",
            kwh = 2.5,
            price = 3.0,
            onResult = { booking ->
                assertNotNull(booking)
                assertEquals("station_abc", booking.stationId)
                assertEquals("driver_john", booking.driverId)
                assertEquals(2.5, booking.selectedKwh, 0.001)
                assertEquals(3.0, booking.pricePerKwh, 0.001)
                assertEquals(7.5, booking.totalAmount, 0.001)
            }
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun testViewModel_walletTopUp() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        // Offline wallet balance starts at 85.50 in offline mode
        viewModel.selectRole(ChargeMateRole.DRIVER)
        viewModel.topUpWallet(25.0)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(110.50, viewModel.driverWalletBalance.value, 0.001)
    }

    @Test
    fun testViewModel_oneStationIntentConstraint() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        var loginSuccess = false
        viewModel.loginWithServer("john@example.com", "password", ChargeMateRole.DRIVER) { success ->
            loginSuccess = success
        }
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(loginSuccess)

        val driverId = viewModel.driverId.value
        assertTrue(driverId.isNotEmpty())

        // Express intent on station_seed_1
        viewModel.toggleIntent("station_seed_1")
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify driver is in station_seed_1 intent set
        val intents1 = viewModel.stationIntents.value
        assertTrue(intents1["station_seed_1"]?.contains(driverId) == true)

        // Express intent on station_seed_2
        viewModel.toggleIntent("station_seed_2")
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify driver is in station_seed_2 intent set and NOT in station_seed_1 anymore
        val intents2 = viewModel.stationIntents.value
        assertTrue(intents2["station_seed_2"]?.contains(driverId) == true)
        assertTrue(intents2["station_seed_1"]?.contains(driverId) != true)

        // Toggle intent OFF for station_seed_2
        viewModel.toggleIntent("station_seed_2")
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify driver is NOT in station_seed_2 anymore
        val intents3 = viewModel.stationIntents.value
        assertTrue(intents3["station_seed_2"]?.contains(driverId) != true)
    }
}
