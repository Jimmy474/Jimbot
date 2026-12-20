package com.jimmy.classes

import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Utility object for creating and using loggers throughout the application.
 */
object JimLogger {
    /**
     * Creates a logger for the specified class.
     *
     * @param clazz The class to create the logger for
     * @return A logger instance for the specified class
     */
    fun getLogger(clazz: Class<*>): Logger = LoggerFactory.getLogger(clazz)
    val commandLogger: Logger = LoggerFactory.getLogger("commandLogger")
}

/**
 * Extension function to get a logger for the class.
 *
 * @return A logger instance for the class
 */
inline fun <reified T : Any> T.logger(): Logger = JimLogger.getLogger(T::class.java)
