package com.jimmy.database

import com.jimmy.classes.logger
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.Database

object DatabaseFactory {
    val log = logger()
    fun init(url: String, user: String, pass: String): Database {
        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:postgresql://$url"
            driverClassName = "org.postgresql.Driver"
            username = user
            password = pass
            maximumPoolSize = 10
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
            validate()
        }

        val dataSource = HikariDataSource(config)
        val flyway = Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .baselineOnMigrate(true)
            .validateMigrationNaming(true)
            .load()
            .migrate()
        log.info("Flyway Migration Result : ${flyway.success}")
        return Database.connect(dataSource)
    }
}
