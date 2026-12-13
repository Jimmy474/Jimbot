package com.jimmy.database

import com.jimmy.classes.AggregationPeriod
import com.jimmy.classes.PointReason
import kotlinx.datetime.*
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Clock
import kotlin.time.Instant

object PointAggregates : ULongIdTable("point_aggregates") {
	val player = reference("player", Players)
	val points = float("points")
	val reason = enumeration("reason", PointReason::class)
	val period = enumeration("period", AggregationPeriod::class)
	val periodStart = timestamp("period_start")

	init {
		uniqueIndex(player, reason, period, periodStart)
	}
}

class PointAggregate(
	id: EntityID<ULong>
) : ULongEntity(id) {
	companion object : ULongEntityClass<PointAggregate>(PointAggregates)

	var player by Player referencedOn PointAggregates.player
	var points by PointAggregates.points
	var reason by PointAggregates.reason
	var period by PointAggregates.period
	var periodStart by PointAggregates.periodStart

	fun toDTO(): PointAggregateDTO = PointAggregateDTO(id.value, player.id.value, points, reason, period, periodStart)

	fun fromDTO(dto: PointAggregateDTO) {
		player = Player.findById(dto.player)!!
		points = dto.points
		reason = dto.reason
		period = dto.period
		periodStart = dto.periodStart
	}
}

@Serializable
data class PointAggregateDTO(
	val id: ULong,
	val player: String,
	val points: Float,
	val reason: PointReason,
	val period: AggregationPeriod,
	val periodStart: Instant
)

class PointAggregateService(
	val database: Database
) {
	suspend fun crunch() =
		query {
			val now =
				Clock.System
					.now()
					.toLocalDateTime(TimeZone.UTC)
					.date
			val currentMonthStart = LocalDate(now.year, now.month.number, 1).atStartOfDayIn(TimeZone.UTC)
			val currentYearStart = LocalDate(now.year, 1, 1).atStartOfDayIn(TimeZone.UTC)

			exec("SELECT pg_advisory_xact_lock(8085, 1);")

			exec(
				"""
				INSERT INTO point_aggregates (player,points,reason,period,period_start)
				SELECT
				    player,
				    SUM(points),
				    reason,
				    CASE
				        WHEN created_at >= '$currentYearStart'::timestamptz
				            THEN 'MONTH'
				        ELSE 'YEAR'
				    END,
				    date_trunc(
				        CASE
				            WHEN created_at >= '$currentYearStart'::timestamptz
				                THEN 'month'
				            ELSE 'year'
				        END,
				        created_at,
				        'UTC'
				    )
				FROM points
				WHERE created_at < '$currentMonthStart'::timestamptz
				GROUP BY
				    player,
				    reason,
				    CASE
				        WHEN created_at >= '$currentYearStart'::timestamptz
				            THEN 'MONTH'
				        ELSE 'YEAR'
				    END,
				    date_trunc(
				        CASE
				            WHEN created_at >= '$currentYearStart'::timestamptz
				                THEN 'month'
				            ELSE 'year'
				        END,
				        created_at,
				        'UTC'
				    )
				ON CONFLICT (player, reason, period, period_start)
				DO UPDATE SET
				    points = point_aggregates.points + EXCLUDED.points
				""".trimIndent()
			)

			exec("DELETE FROM points WHERE created_at < '$currentMonthStart'::timestamptz")
		}

	private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}