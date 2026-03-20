package com.jimmy.database

import com.jimmy.classes.logger
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.javatime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

object Events : IdTable<ULong>("events") {
    override val id = ulong("id").uniqueIndex().entityId()
    val name = varchar("name", length = 25)
    val startTs = timestamp("start_ts").nullable()
    val endTs = timestamp("end_ts").nullable()
    val hasDuration = bool("has_duration").default(false)
}

class Event(id: EntityID<ULong>) : Entity<ULong>(id) {
    companion object : EntityClass<ULong, Event>(Events)

    var name by Events.name
    var startTs by Events.startTs
    var endTs by Events.endTs
    var hasDuration by Events.hasDuration

    fun toDTO() = EventDTO(id.value, name, hasDuration, startTs?.toKotlinInstant(), endTs?.toKotlinInstant())
    fun fromDTO(dto: EventDTO) {
        name = dto.name
        startTs = dto.startTs?.toJavaInstant()
        endTs = dto.endTs?.toJavaInstant()
        hasDuration = dto.hasDuration
    }

    override fun toString(): String {
        return "Event(id=$id, name='$name', startTs=$startTs, endTs=$endTs, hasDuration=$hasDuration)"
    }
}

@Serializable
data class EventDTO(
    val id: ULong,
    val name: String,
    val hasDuration: Boolean = false,
    val startTs: Instant? = null,
    val endTs: Instant? = null,
)

class EventService(val database: Database) {
    private val log = logger()

    suspend fun addEvent(event: EventDTO): ULong = query {
        Event.new(event.id) { fromDTO(event) }.id.value
    }

    suspend fun getEventById(id: ULong): EventDTO? = query {
        Event.findById(id)?.toDTO()
    }

    suspend fun addSETimestamp(cnId: ULong, hasDur: Boolean, sts: Instant, ets: Instant? = null) = query {
        Event.findByIdAndUpdate(cnId) {
            it.startTs = sts.toJavaInstant()
            it.endTs = ets?.toJavaInstant()
            it.hasDuration = hasDur
        }?.toDTO()
    }

    suspend fun deleteEvent(cnId: ULong) = query {
        Event.findById(cnId)?.delete()
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }
}
