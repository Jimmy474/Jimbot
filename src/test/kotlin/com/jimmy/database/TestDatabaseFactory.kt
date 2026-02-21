package com.jimmy.database

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource

/**
 * Factory for creating test databases using H2 in-memory database.
 * This allows tests to run without requiring a PostgreSQL instance.
 */
object TestDatabaseFactory {
    /**
     * Initialize a test database with H2 in-memory database.
     * @return Database instance
     */
    fun init(): Database {
        val config = HikariConfig().apply {
            driverClassName = "org.h2.Driver"
            jdbcUrl = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1"
            maximumPoolSize = 3
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
            validate()
        }

        val dataSource = HikariDataSource(config)
        return Database.connect(dataSource)
    }

    /**
     * Create all tables needed for testing.
     * @param database The database instance
     */
    fun createTables(database: Database) {
        transaction(database) {
            SchemaUtils.create(
                UserService.Users,
                TestServerLogService.ServerLogs,
                // Add other tables as needed
            )
        }
    }

    /**
     * Drop all tables.
     * @param database The database instance
     */
    fun dropTables(database: Database) {
        transaction(database) {
            SchemaUtils.drop(
                UserService.Users,
                TestServerLogService.ServerLogs,
                // Add other tables as needed
            )
        }
    }
}
