package com.jimmy.database

import com.jimmy.JimbotStorage
import com.jimmy.classes.PointReason
import com.jimmy.roundTo
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.math.ceil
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
                points = award.points.roundTo(2)
                reason = award.reason
            }
        }
    }

    suspend fun addPoint(playerId: String, points: Float, reason: PointReason) = query {
        Point.new {
            this.player = Player.findById(playerId)!!
            this.points = points.roundTo(2)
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

    suspend fun getActivitySummary(playerId: String): ActivitySummary {
        val newPoints = getSummary(playerId)
        val total = newPoints.values.sum()
        val penaltyLimit = JimbotStorage.data.points["penalty_limit"] ?: 0f

        return ActivitySummary(
            points = newPoints,
            total = total,
            penaltyLimit = penaltyLimit,
            isInactive = total <= penaltyLimit
        )
    }

    suspend fun pruneOlderThan(days: Int) = query {
        Points.deleteWhere { Points.createdAt less Clock.System.now().minus(days.days) }
        Unit
    }

    suspend fun getPointsForClan(clanTag: String, page: Int = 1, limit: Int = 10, before: Instant?, after: Instant?): List<PointRank> = query {
        val totalPoints = Points.points.sum()
        val safePage = page.coerceAtLeast(1)
        val offset = ((safePage - 1) * limit).toLong()

        val rows = (Points innerJoin Players innerJoin Clans)
            .select(totalPoints, Players.name, Players.user)
            .where {
                (Clans.tag eq clanTag).and {
                    if (before != null) Points.createdAt less before else Op.TRUE
                }.and {
                    if (after != null) Points.createdAt greater after else Op.TRUE
                }
            }
            .groupBy(Players.id)
            .orderBy(totalPoints to SortOrder.DESC, Players.id to SortOrder.ASC)
            .limit(limit)
            .offset(offset)
            .toList()

        rows.map {
            PointRank(it[Players.name], it[totalPoints] ?: 0f, it[Players.user].value)
        }
    }


    suspend fun getPointsPageCountForClan(clanTag: String, pageSize: Int = 10, before: Instant?, after: Instant?): Int = query {
        val playerCount = (Points innerJoin Players innerJoin Clans)
            .select(Players.id)
            .withDistinct()
            .where {
                (Clans.tag eq clanTag).and {
                    if (before != null) Points.createdAt less before else Op.TRUE
                }.and {
                    if (after != null) Points.createdAt greater after else Op.TRUE
                }
            }
            .count()

        if (playerCount == 0L) 0 else ceil(playerCount.toDouble() / pageSize).toInt()
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }

    data class ActivitySummary(
        val points: Map<PointReason, Float>,
        val total: Float,
        val penaltyLimit: Float,
        val isInactive: Boolean
    )
    data class PointRank(val playerName: String, val points: Float, val userId: ULong)
}