package com.ardimension.data.repository

import com.ardimension.data.database.MeasurementDao
import com.ardimension.data.database.MeasurementEntity
import com.ardimension.data.model.MeasurementSnapshot
import com.ardimension.util.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository for managing measurement data.
 * Provides a clean API for the UI layer to interact with the database,
 * abstracting away the data source implementation details.
 *
 * @property dao The MeasurementDao for database operations
 */
class MeasurementRepository(private val dao: MeasurementDao) {

    companion object {
        private const val TAG = "MeasurementRepository"
        private const val DEFAULT_MIN_CONFIDENCE = 0.5f
    }

    /**
     * Saves a new measurement snapshot to the database.
     *
     * @param snapshot The measurement snapshot to save
     * @param userNotes Optional user notes
     * @return The ID of the saved measurement
     */
    suspend fun saveMeasurement(snapshot: MeasurementSnapshot, userNotes: String = ""): String {
        return try {
            val entity = MeasurementEntity.fromDomainModel(snapshot, userNotes)
            dao.insertMeasurement(entity)

            AppLogger.debug(TAG, "Measurement saved: ${entity.id}")
            entity.id
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to save measurement", e)
            throw e
        }
    }

    /**
     * Saves multiple measurement snapshots to the database.
     *
     * @param snapshots List of measurement snapshots to save
     * @return Number of measurements saved
     */
    suspend fun saveMeasurements(snapshots: List<MeasurementSnapshot>): Int {
        return try {
            val entities = snapshots.map { MeasurementEntity.fromDomainModel(it) }
            dao.insertMeasurements(entities)

            AppLogger.debug(TAG, "Saved ${entities.size} measurements")
            entities.size
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to save measurements", e)
            throw e
        }
    }

    /**
     * Fetches all measurements from the database.
     *
     * @return Flow of list of measurement snapshots
     */
    fun fetchAllMeasurements(): Flow<List<MeasurementSnapshot>> {
        return dao.getAllMeasurements().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    /**
     * Fetches a specific measurement by ID.
     *
     * @param id The measurement ID
     * @return The measurement snapshot, or null if not found
     */
    suspend fun fetchMeasurementById(id: String): MeasurementSnapshot? {
        return try {
            dao.getMeasurementById(id)?.toDomainModel()
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to fetch measurement: $id", e)
            null
        }
    }

    /**
     * Deletes a measurement by ID.
     *
     * @param id The measurement ID to delete
     * @return true if deletion was successful, false otherwise
     */
    suspend fun deleteMeasurement(id: String): Boolean {
        return try {
            val rowsDeleted = dao.deleteMeasurementById(id)
            val success = rowsDeleted > 0

            if (success) {
                AppLogger.debug(TAG, "Measurement deleted: $id")
            } else {
                AppLogger.debug(TAG, "No measurement found to delete: $id")
            }

            success
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to delete measurement: $id", e)
            false
        }
    }

    /**
     * Deletes a measurement snapshot.
     *
     * @param snapshot The measurement snapshot to delete
     * @return true if deletion was successful, false otherwise
     */
    suspend fun deleteMeasurement(snapshot: MeasurementSnapshot): Boolean {
        return deleteMeasurement(snapshot.id)
    }

    /**
     * Fetches measurements within a time range.
     *
     * @param startTime Start timestamp in milliseconds
     * @param endTime End timestamp in milliseconds
     * @return Flow of list of measurement snapshots
     */
    fun fetchMeasurementsByTimeRange(startTime: Long, endTime: Long): Flow<List<MeasurementSnapshot>> {
        return dao.getMeasurementsByTimeRange(startTime, endTime).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    /**
     * Fetches measurements of a specific scene type.
     *
     * @param sceneType The scene type to filter by
     * @return Flow of list of measurement snapshots
     */
    fun fetchMeasurementsBySceneType(sceneType: String): Flow<List<MeasurementSnapshot>> {
        return dao.getMeasurementsBySceneType(sceneType).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    /**
     * Fetches only reliable measurements (above confidence threshold).
     *
     * @param minConfidence Minimum confidence threshold (default 0.5)
     * @return Flow of list of reliable measurement snapshots
     */
    fun fetchReliableMeasurements(minConfidence: Float = DEFAULT_MIN_CONFIDENCE): Flow<List<MeasurementSnapshot>> {
        return dao.getReliableMeasurements(minConfidence).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    /**
     * Gets the total count of measurements in the database.
     *
     * @return Number of measurements
     */
    suspend fun getMeasurementCount(): Int {
        return try {
            dao.getMeasurementCount()
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get measurement count", e)
            0
        }
    }

    /**
     * Fetches the most recent measurement.
     *
     * @return The latest measurement snapshot, or null if no measurements exist
     */
    suspend fun fetchLatestMeasurement(): MeasurementSnapshot? {
        return try {
            dao.getLatestMeasurement()?.toDomainModel()
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to fetch latest measurement", e)
            null
        }
    }

    /**
     * Deletes all measurements from the database.
     * Use with caution!
     *
     * @return Number of measurements deleted
     */
    suspend fun deleteAllMeasurements(): Int {
        return try {
            val count = dao.deleteAllMeasurements()
            AppLogger.debug(TAG, "Deleted all measurements: $count")
            count
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to delete all measurements", e)
            0
        }
    }

    /**
     * Updates the user notes for a specific measurement.
     *
     * @param id The measurement ID
     * @param notes The new user notes
     * @return true if update was successful, false otherwise
     */
    suspend fun updateUserNotes(id: String, notes: String): Boolean {
        return try {
            val rowsUpdated = dao.updateUserNotes(id, notes)
            val success = rowsUpdated > 0

            if (success) {
                AppLogger.debug(TAG, "User notes updated for measurement: $id")
            }

            success
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to update user notes: $id", e)
            false
        }
    }

    /**
     * Fetches measurements that have user notes.
     *
     * @return Flow of list of measurement snapshots with notes
     */
    fun fetchMeasurementsWithNotes(): Flow<List<MeasurementSnapshot>> {
        return dao.getMeasurementsWithNotes().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    /**
     * Checks if any measurements exist in the database.
     *
     * @return true if at least one measurement exists, false otherwise
     */
    suspend fun hasMeasurements(): Boolean {
        return getMeasurementCount() > 0
    }
}
