package com.ardimension.util

import android.util.Log

/**
 * Centralized logging utility for the AR Dimension app.
 * Provides consistent logging across the application with different log levels.
 */
object AppLogger {

    private const val APP_TAG_PREFIX = "ARDimension"

    // Log level configuration
    private var minLogLevel = Log.DEBUG

    /**
     * Log level enum for configuration.
     */
    enum class LogLevel(val value: Int) {
        VERBOSE(Log.VERBOSE),
        DEBUG(Log.DEBUG),
        INFO(Log.INFO),
        WARN(Log.WARN),
        ERROR(Log.ERROR),
        ASSERT(Log.ASSERT)
    }

    /**
     * Sets the minimum log level. Logs below this level will not be output.
     *
     * @param level The minimum LogLevel to output
     */
    fun setMinLogLevel(level: LogLevel) {
        minLogLevel = level.value
    }

    /**
     * Logs a debug message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     */
    fun debug(tag: String, message: String) {
        if (minLogLevel <= Log.DEBUG) {
            Log.d(formatTag(tag), message)
        }
    }

    /**
     * Logs an info message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     */
    fun info(tag: String, message: String) {
        if (minLogLevel <= Log.INFO) {
            Log.i(formatTag(tag), message)
        }
    }

    /**
     * Logs a warning message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     */
    fun warn(tag: String, message: String) {
        if (minLogLevel <= Log.WARN) {
            Log.w(formatTag(tag), message)
        }
    }

    /**
     * Logs an error message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     * @param throwable Optional throwable to log
     */
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        if (minLogLevel <= Log.ERROR) {
            if (throwable != null) {
                Log.e(formatTag(tag), message, throwable)
            } else {
                Log.e(formatTag(tag), message)
            }
        }
    }

    /**
     * Logs a verbose message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     */
    fun verbose(tag: String, message: String) {
        if (minLogLevel <= Log.VERBOSE) {
            Log.v(formatTag(tag), message)
        }
    }

    /**
     * Logs a WTF (What a Terrible Failure) message.
     *
     * @param tag The log tag (will be prefixed with app name)
     * @param message The message to log
     * @param throwable Optional throwable to log
     */
    fun wtf(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.wtf(formatTag(tag), message, throwable)
        } else {
            Log.wtf(formatTag(tag), message)
        }
    }

    /**
     * Logs method entry for debugging complex flows.
     *
     * @param tag The log tag
     * @param methodName The name of the method being entered
     */
    fun enter(tag: String, methodName: String) {
        debug(tag, "→ Entering $methodName")
    }

    /**
     * Logs method exit for debugging complex flows.
     *
     * @param tag The log tag
     * @param methodName The name of the method being exited
     */
    fun exit(tag: String, methodName: String) {
        debug(tag, "← Exiting $methodName")
    }

    /**
     * Logs a timing measurement.
     *
     * @param tag The log tag
     * @param operation The operation being timed
     * @param durationMs Duration in milliseconds
     */
    fun timing(tag: String, operation: String, durationMs: Long) {
        debug(tag, "⏱ $operation took ${durationMs}ms")
    }

    /**
     * Creates a formatted tag with app prefix.
     *
     * @param tag The base tag
     * @return Formatted tag string
     */
    private fun formatTag(tag: String): String {
        return "$APP_TAG_PREFIX:$tag"
    }

    /**
     * Logs an exception with context.
     *
     * @param tag The log tag
     * @param context Description of what was happening when the exception occurred
     * @param throwable The exception that occurred
     */
    fun exception(tag: String, context: String, throwable: Throwable) {
        error(tag, "Exception in $context: ${throwable.message}", throwable)
    }

    /**
     * Logs a network request.
     *
     * @param tag The log tag
     * @param method HTTP method (GET, POST, etc.)
     * @param url The request URL
     */
    fun networkRequest(tag: String, method: String, url: String) {
        debug(tag, "🌐 $method $url")
    }

    /**
     * Logs a network response.
     *
     * @param tag The log tag
     * @param statusCode HTTP status code
     * @param url The request URL
     * @param durationMs Request duration in milliseconds
     */
    fun networkResponse(tag: String, statusCode: Int, url: String, durationMs: Long) {
        debug(tag, "🌐 Response $statusCode from $url (${durationMs}ms)")
    }

    /**
     * Logs an AR event.
     *
     * @param tag The log tag
     * @param event Description of the AR event
     */
    fun arEvent(tag: String, event: String) {
        info(tag, "🎯 AR: $event")
    }

    /**
     * Logs a measurement event.
     *
     * @param tag The log tag
     * @param measurement Description of the measurement
     * @param value The measured value
     * @param unit The unit of measurement
     */
    fun measurement(tag: String, measurement: String, value: Float, unit: String) {
        info(tag, "📏 $measurement: ${String.format("%.2f", value)}$unit")
    }

    /**
     * Utility function to measure and log execution time of a block.
     *
     * @param tag The log tag
     * @param operation Description of the operation
     * @param block The code block to measure
     * @return Result of the block execution
     */
    inline fun <T> measureTime(tag: String, operation: String, block: () -> T): T {
        val startTime = System.currentTimeMillis()
        val result = block()
        val duration = System.currentTimeMillis() - startTime
        timing(tag, operation, duration)
        return result
    }
}
