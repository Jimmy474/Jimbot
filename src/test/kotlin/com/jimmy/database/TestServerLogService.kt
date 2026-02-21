package com.jimmy.database

import com.jimmy.logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.OffsetDateTime

/**
 * A test version of ServerLogService that works with H2 database.
 * This class replaces the PostgreSQL-specific enum handling with a simpler approach for H2.
 */
class TestServerLogService(val database: Database) {
    private val log = logger()

    object ServerLogs : Table("server_logs") {
        val id = long("id").autoIncrement()
        val userId = ulong("user_id")
        val authorizerId = ulong("authorizer_id").nullable()
        // Store enum as string instead of using PostgreSQL enum type
        val type = varchar("type", 50)
        val timestamp = timestampWithTimeZone("timestamp")
        val notes = text("notes").nullable()
        val roles = text("roles").nullable()
        val nickname = text("nickname").nullable()

        override val primaryKey = PrimaryKey(id)
    }

    fun init() {
        try {
            transaction(database) {
                SchemaUtils.create(ServerLogs)
                val tableExists = ServerLogs.exists()
                if (tableExists) log.info("ServerLogs table created successfully")
                else log.error("Failed to create ServerLogs table")
            }
        } catch (e: Exception) {
            log.error("Error during initialization: ${e.message}", e)
            throw e
        }
    }

    suspend fun logUserJoin(userId: ULong, clanName: String, authorizerId: ULong): Long = query {
        ServerLogs.insert {
            it[this.userId] = userId
            it[this.authorizerId] = authorizerId
            it[this.type] = ServerLogType.JOIN.name
            it[this.notes] = clanName
        }[ServerLogs.id]
    }

    suspend fun logUserServerJoin(userId: ULong): Long = query {
        ServerLogs.insert {
            it[this.userId] = userId
            it[this.type] = ServerLogType.SERVER_JOIN.name
            it[this.notes] = "Joined The Server"
        }[ServerLogs.id]
    }

    suspend fun logUserExit(userId: ULong, authorizerId: ULong? = null, reason: String? = null): Long = query {
        ServerLogs.insert {
            it[this.userId] = userId
            it[this.authorizerId] = authorizerId
            it[this.type] = ServerLogType.EXIT.name
            it[this.notes] = reason
        }[ServerLogs.id]
    }

    suspend fun logUserServerExit(userId: ULong, roles: String?, nickname: String? = null): Long = query {
        ServerLogs.insert {
            it[this.userId] = userId
            it[this.type] = ServerLogType.SERVER_EXIT.name
            it[this.notes] = "Left The Server"
            it[this.roles] = roles
            it[this.nickname] = nickname
        }[ServerLogs.id]
    }

    suspend fun getServerLogsByUserId(userId: ULong): List<ServerLog> = query {
        ServerLogs.selectAll().where { ServerLogs.userId eq userId }
            .mapNotNull { row ->
                ServerLog(
                    id = row[ServerLogs.id],
                    userId = row[ServerLogs.userId],
                    authorizerId = row[ServerLogs.authorizerId],
                    type = ServerLogType.valueOf(row[ServerLogs.type]),
                    timestamp = row[ServerLogs.timestamp],
                    notes = row[ServerLogs.notes],
                    roles = row[ServerLogs.roles],
                    nickname = row[ServerLogs.nickname]
                )
            }
    }

    suspend fun getLatestServerLogByUserId(userId: ULong): ServerLog? {
        val logs = getServerLogsByUserId(userId)
        return logs.maxByOrNull { it.timestamp }
    }

    suspend fun getLatestServerLogByUserIdAndType(userId: ULong, logType: ServerLogType): ServerLog? {
        val logs = getServerLogsByUserId(userId).filter { it.type == logType }
        return logs.maxByOrNull { it.timestamp }
    }

    suspend fun getServerLogsByUserIdAndType(userId: ULong, logType: ServerLogType): List<ServerLog> = 
        getServerLogsByUserId(userId).filter { it.type == logType }

    private suspend fun <T> query(block: JdbcTransaction.() -> T): T = withContext(Dispatchers.IO) {
        transaction(database) { block() }
    }
}
