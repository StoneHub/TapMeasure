package com.ardimension.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for measurement operations.
 * Provides database operations for storing and retrieving measurement snapshots.
 */
@Dao
interface MeasurementDao {

    /**
     * Inserts a new measurement into the database.
     * If a measurement with the same ID exists, it will be replaced.
     *
     * @param measurement The measurement entity to insert
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: MeasurementEntity)

    /**
     * Inserts multiple measurements into the database.
     *
     * @param measurements List of measurement entities to insert
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(measurements: List<MeasurementEntity>)

    /**
     * Updates an existing measurement in the database.
     *
     * @param measurement The measurement entity to update
     * @return Number of rows updated
     */
    @Update
    suspend fun updateMeasurement(measurement: MeasurementEntity): Int

    /**
     * Deletes a measurement from the database.
     *
     * @param measurement The measurement entity to delete
     */
    @Delete
    suspend fun deleteMeasurement(measurement: MeasurementEntity)

    /**
     * Gets all measurements ordered by timestamp (most recent first).
     * Returns a Flow that emits updates whenever the data changes.
     *
     * @return Flow of list of all measurements
     */
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC")
    fun getAllMeasurements(): Flow<List<MeasurementEntity>>

    /**
     * Gets a specific measurement by its ID.
     *
     * @param id The unique identifier of the measurement
     * @return The measurement entity, or null if not found
     */
    @Query("SELECT * FROM measurements WHERE id = :id")
    suspend fun getMeasurementById(id: String): MeasurementEntity?

    /**
     * Deletes a measurement by its ID.
     *
     * @param id The unique identifier of the measurement to delete
     * @return Number of rows deleted
     */
    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: String): Int

    /**
     * Gets measurements within a specific time range.
     *
     * @param startTime Start timestamp (inclusive)
     * @param endTime End timestamp (inclusive)
     * @return Flow of list of measurements in the time range
     */
    @Query("SELECT * FROM measurements WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    fun getMeasurementsByTimeRange(startTime: Long, endTime: Long): Flow<List<MeasurementEntity>>

    /**
     * Gets measurements of a specific scene type.
     *
     * @param sceneType The scene type to filter by
     * @return Flow of list of measurements matching the scene type
     */
    @Query("SELECT * FROM measurements WHERE sceneType = :sceneType ORDER BY timestamp DESC")
    fun getMeasurementsBySceneType(sceneType: String): Flow<List<MeasurementEntity>>

    /**
     * Gets measurements with confidence above a threshold.
     *
     * @param minConfidence Minimum confidence threshold (0.0 to 1.0)
     * @return Flow of list of reliable measurements
     */
    @Query("SELECT * FROM measurements WHERE overallConfidence >= :minConfidence ORDER BY timestamp DESC")
    fun getReliableMeasurements(minConfidence: Float): Flow<List<MeasurementEntity>>

    /**
     * Gets the count of all measurements in the database.
     *
     * @return Total number of measurements
     */
    @Query("SELECT COUNT(*) FROM measurements")
    suspend fun getMeasurementCount(): Int

    /**
     * Gets the most recent measurement.
     *
     * @return The most recent measurement entity, or null if no measurements exist
     */
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestMeasurement(): MeasurementEntity?

    /**
     * Deletes all measurements from the database.
     * Use with caution!
     *
     * @return Number of rows deleted
     */
    @Query("DELETE FROM measurements")
    suspend fun deleteAllMeasurements(): Int

    /**
     * Gets the oldest measurement.
     *
     * @return The oldest measurement entity, or null if no measurements exist
     */
    @Query("SELECT * FROM measurements ORDER BY timestamp ASC LIMIT 1")
    suspend fun getOldestMeasurement(): MeasurementEntity?

    /**
     * Gets measurements with user notes.
     *
     * @return Flow of list of measurements that have non-empty user notes
     */
    @Query("SELECT * FROM measurements WHERE userNotes != '' ORDER BY timestamp DESC")
    fun getMeasurementsWithNotes(): Flow<List<MeasurementEntity>>

    /**
     * Updates the user notes for a specific measurement.
     *
     * @param id The measurement ID
     * @param notes The new user notes
     * @return Number of rows updated
     */
    @Query("UPDATE measurements SET userNotes = :notes WHERE id = :id")
    suspend fun updateUserNotes(id: String, notes: String): Int
}
