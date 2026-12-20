package com.jimmy.database

import com.jimmy.classes.logger
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.Database

object DatabaseFactory {
    val log = logger()
    lateinit var dataSource: HikariDataSource private set
    fun init(url: String, user: String, pass: String): Database {
        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:postgresql://$url?reWriteBatchedInserts=true"
            driverClassName = "org.postgresql.Driver"
            username = user
            password = pass
            maximumPoolSize = 10
            minimumIdle = 2
            idleTimeout = 300_000
            keepaliveTime = 60_000
            maxLifetime = 1_800_000
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_READ_COMMITTED"
            validate()
        }

        dataSource = HikariDataSource(config)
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
