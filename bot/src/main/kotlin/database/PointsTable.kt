package com.jimmy.database

import com.jimmy.classes.PointReason
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.sum
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object Points: ULongIdTable("points"){
    val player = reference("player", Players)
    val points = float("points")
    val reason = enumeration("reason", PointReason::class)
    val createdAt = timestamp("created_at").defaultExpression(CurrentTimestamp)
}

class Point(id: EntityID<ULong>): ULongEntity(id){
    companion object : ULongEntityClass<Point>(Points)

    var player by Player referencedOn Points.player
    var points by Points.points
    var reason by Points.reason
    var createdAt by Points.createdAt

    fun toDTO(): PointDTO = PointDTO(player.id.value, points, reason, createdAt)
    fun fromDTO(dto: PointDTO) {
        player = Player.findById(dto.playerId)!!
        points = dto.points
        reason = dto.reason
        createdAt = dto.createdAt
    }
    override fun toString(): String = toDTO().toString()
}

@Serializable
data class PointDTO(val playerId: String, val points: Float, val reason: PointReason, val createdAt: Instant)

class PointService(val database: Database){

    data class Award(val playerId: String, val points: Float, val reason: PointReason)

    suspend fun saveAwards(awards: List<Award>)  = query{
        awards.filter { it.points != 0f }.forEach { award ->
            Point.new {
                player = Player.findById(award.playerId)!!
                points = award.points
                reason = award.reason
            }
        }
    }

    suspend fun recordDonations(playerId: String, donations: Int, received: Int, donationDivisor: Float, receivedDivisor: Float) = query {
        saveAwards(buildList {
            if (donationDivisor > 0) add(Award(playerId, donations / donationDivisor, PointReason.DONATIONS))
            if (receivedDivisor > 0) add(Award(playerId, received / receivedDivisor, PointReason.DONATIONS_RECEIVED))
        })
    }

    suspend fun addPoint(playerId: String, points: Float, reason: PointReason) = query {
        Point.new {
            this.player = Player.findById(playerId)!!
            this.points = points
            this.reason = reason
        }
    }

    suspend fun getPoints(playerId: String): Float = query {
        val total = Points.points.sum()
        Points.select(total).where { Points.player eq playerId }.single()[total] ?: 0f
    }

    suspend fun getSummary(playerId: String): Map<PointReason, Float> = query {
        val total = Points.points.sum()
        Points.select(Points.reason, total)
            .where { Points.player eq playerId }
            .groupBy(Points.reason)
            .associate { it[Points.reason] to (it[total] ?: 0f) }
    }

    suspend fun pruneOlderThan(days: Int) = query {
        Points.deleteWhere { Points.createdAt less Clock.System.now().minus(days.days) }
        Unit
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}