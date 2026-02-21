package com.jimmy.database

import com.jimmy.logger
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.OffsetDateTime

object ServerLogs : ULongIdTable("server_logs") {
    val userId = ulong("user_id")
    val authorizerId = ulong("authorizer_id").nullable()
    val type = enumeration<ServerLogType>("type")
    val timestamp = timestampWithTimeZone("timestamp").default(OffsetDateTime.now())
    val notes = text("notes").nullable()
    val roles = array<ULong>("roles").default(emptyList())
    val nickname = text("nickname").nullable()
}

class ServerLog(id: EntityID<ULong>) : ULongEntity(id) {
    companion object : ULongEntityClass<ServerLog>(ServerLogs)
    var userId by ServerLogs.userId
    var authorizerId by ServerLogs.authorizerId
    var type by ServerLogs.type
    var timestamp by ServerLogs.timestamp
    var notes by ServerLogs.notes
    var roles by ServerLogs.roles
    var nickname by ServerLogs.nickname

    fun toDTO(): ServerLogDTO = ServerLogDTO(id.value, userId, authorizerId, type, timestamp, notes, roles, nickname)
    fun fromDTO(dto: ServerLogDTO) {
        userId = dto.userId
        authorizerId = dto.authorizerId
        type = dto.type
        timestamp = dto.timestamp
        notes = dto.notes
        roles = dto.roles
        nickname = dto.nickname
    }

    override fun toString(): String {
        return "ServerLog(id=$id, userId=$userId, authorizerId=$authorizerId, type=$type, timestamp=$timestamp, notes=$notes, roles=$roles, nickname=$nickname)"
    }
}

data class ServerLogDTO(val id: ULong, val userId: ULong, val authorizerId: ULong?, val type: ServerLogType, val timestamp: OffsetDateTime, val notes: String?, val roles: List<ULong>, val nickname: String?)

class ServerLogService(val database: Database) {
    private val log = logger()


    fun init() {
        try {
            transaction {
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

    suspend fun logUserJoin(userId: ULong, clanName: String, authorizerId: ULong): ULong = query {
        ServerLog.new {
            this.userId = userId
            this.authorizerId = authorizerId
            this.type = ServerLogType.JOIN
            this.notes = clanName
        }.id.value
    }

    suspend fun logUserServerJoin(userId: ULong): ULong = query {
        ServerLog.new {
            this.userId = userId
            this.type = ServerLogType.SERVER_JOIN
            this.notes = "Joined The Server"
        }.id.value
    }

    suspend fun logUserExit(userId: ULong, authorizerId: ULong? = null, reason: String? = null): ULong = query {
        ServerLog.new {
            this.userId = userId
            this.authorizerId = authorizerId
            this.type = ServerLogType.EXIT
            this.notes = reason
        }.id.value
    }

    suspend fun logUserServerExit(userId: ULong, roles: List<ULong>, nickname: String? = null): ULong = query {
        ServerLog.new {
            this.userId = userId
            this.type = ServerLogType.SERVER_EXIT
            this.notes = "Left The Server"
            this.roles = roles
            this.nickname = nickname
        }.id.value
    }

    suspend fun getServerLogsByUserId(userId: ULong): List<ServerLogDTO> = query {
        ServerLog.find { ServerLogs.userId eq userId }.map{ it.toDTO() }
    }

    suspend fun getLatestServerLogByUserId(userId: ULong): ServerLogDTO? {
        val logs = getServerLogsByUserId(userId)
        return logs.maxByOrNull { it.timestamp }
    }

    suspend fun getLatestServerLogByUserIdAndType(userId: ULong, logType: ServerLogType): ServerLogDTO? {
        val logs = getServerLogsByUserId(userId).filter { it.type == logType }
        return logs.maxByOrNull { it.timestamp }
    }

    suspend fun getServerLogsByUserIdAndType(userId: ULong, logType: ServerLogType): List<ServerLogDTO> = getServerLogsByUserId(userId).filter { it.type == logType }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }

}

enum class ServerLogType {
    JOIN,
    EXIT,
    SERVER_EXIT,
    SERVER_JOIN
}