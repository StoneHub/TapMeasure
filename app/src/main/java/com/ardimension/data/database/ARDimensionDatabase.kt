package com.ardimension.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.ardimension.util.AppLogger

/**
 * Room database for AR Dimension app.
 * Stores measurement snapshots including room dimensions and detected objects.
 *
 * Database version: 1
 * Entities: MeasurementEntity
 */
@Database(
    entities = [MeasurementEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ARDimensionDatabase : RoomDatabase() {

    companion object {
        private const val TAG = "ARDimensionDatabase"
        private const val DATABASE_NAME = "ar_dimension.db"

        @Volatile
        private var INSTANCE: ARDimensionDatabase? = null

        /**
         * Gets the singleton instance of the database.
         * Creates the database if it doesn't exist.
         *
         * @param context Android application context
         * @return ARDimensionDatabase instance
         */
        fun getInstance(context: Context): ARDimensionDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE
                if (instance != null) {
                    instance
                } else {
                    buildDatabase(context).also {
                        INSTANCE = it
                        AppLogger.debug(TAG, "Database instance created")
                    }
                }
            }
        }

        /**
         * Builds the Room database with configuration.
         *
         * @param context Android application context
         * @return Configured ARDimensionDatabase instance
         */
        private fun buildDatabase(context: Context): ARDimensionDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ARDimensionDatabase::class.java,
                DATABASE_NAME
            )
                // Add migration strategies if needed in the future
                // .addMigrations(MIGRATION_1_2)
                // Fallback to destructive migration for development
                // Remove this in production to prevent data loss
                .fallbackToDestructiveMigration()
                .build()
        }

        /**
         * Destroys the database instance.
         * Useful for testing or when you need to reset the database.
         * Call this only when the database is not in use.
         */
        fun destroyInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
                AppLogger.debug(TAG, "Database instance destroyed")
            }
        }
    }

    /**
     * Gets the DAO for measurement operations.
     *
     * @return MeasurementDao instance
     */
    abstract fun measurementDao(): MeasurementDao

    /**
     * Checks if the database is open.
     *
     * @return true if database is open, false otherwise
     */
    fun isDatabaseOpen(): Boolean = isOpen
}
