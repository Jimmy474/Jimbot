package com.jimmy.database

import com.jimmy.logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime

class EventService(val database: Database) {
    private val log = logger()
    object Events : Table("events") {
        val cId = ulong("channel_id")
        val sId = ulong("server_id")
        val name = varchar("name", length = 25)
        val startTs = timestampWithTimeZone("start_ts").nullable()
        val endTs = timestampWithTimeZone("end_ts").nullable()
        val hasDuration = bool("has_duration")

        override val primaryKey = PrimaryKey(cId)
    }

    fun init() {
        try {
            transaction {
                SchemaUtils.create(Events)
                val tableExists = Events.exists()
                if (tableExists) log.info("Events table created successfully")
                else log.error("Failed to Events Users table")
            }
        } catch (e: Exception) {
            log.error("Error during initialization: ${e.message}", e)
            throw e
        }
    }

    suspend fun addEvent(event: Event): ULong = query {
        Events.insert {
            it[cId] = event.cId
            it[sId] = event.sId
            it[name] = event.name
            it[startTs] = event.startTs?.let{ ts -> OffsetDateTime.ofInstant(ts.toJavaInstant(), java.time.ZoneOffset.UTC) }
            it[endTs] = event.endTs?.let{ ts -> OffsetDateTime.ofInstant(ts.toJavaInstant(), java.time.ZoneOffset.UTC) }
            it[hasDuration] = event.hasDuration
        }[Events.cId]
    }

    suspend fun getEventById(cnId: ULong): Event? = query {
        Events.selectAll().where{ Events.cId eq cnId }
            .mapNotNull { row ->
                Event(
                    cId = row[Events.cId],
                    sId = row[Events.sId],
                    name = row[Events.name],
                    startTs = row[Events.startTs]?.toInstant()?.toKotlinInstant(),
                    endTs = row[Events.endTs]?.toInstant()?.toKotlinInstant(),
                    hasDuration = row[Events.hasDuration],
                )
            }
            .singleOrNull()
    }

    suspend fun addSETimestamp(cnId: ULong, hasDur: Boolean, sts: Instant, ets: Instant? = null) = query {
        Events.update({ Events.cId eq cnId }) {
            it[startTs] = sts.let{ ts -> OffsetDateTime.ofInstant(ts.toJavaInstant(), java.time.ZoneOffset.UTC) }
            it[endTs] = ets?.let{ ts -> OffsetDateTime.ofInstant(ts.toJavaInstant(), java.time.ZoneOffset.UTC) }
            it[hasDuration] = hasDur
        }
    }

    suspend fun deleteEvent(cnId: ULong) = query {
        Events.deleteWhere { cId eq cnId }
    }

    private suspend fun <T> query(block: JdbcTransaction.() -> T): T = withContext(Dispatchers.IO) {
        transaction { block() }
    }
}

@Serializable
data class Event(
    val cId: ULong,
    val sId: ULong,
    val name: String,
    val hasDuration: Boolean = false,
    val startTs: Instant? = null,
    val endTs: Instant? = null,
)