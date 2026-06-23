package com.example.data.database

import androidx.room.*
import com.example.data.model.ChargingStation
import kotlinx.coroutines.flow.Flow

@Dao
interface ChargerDao {
    @Query("SELECT * FROM charging_stations ORDER BY id DESC")
    fun getAllStations(): Flow<List<ChargingStation>>

    @Query("SELECT * FROM charging_stations WHERE id = :id")
    suspend fun getStationById(id: Int): ChargingStation?

    @Query("SELECT * FROM charging_stations WHERE hostName = :hostName ORDER BY id DESC")
    fun getStationsByHost(hostName: String): Flow<List<ChargingStation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStation(station: ChargingStation): Long

    @Update
    suspend fun updateStation(station: ChargingStation)

    @Delete
    suspend fun deleteStation(station: ChargingStation)
}
