package com.jimmy.database

import com.jimmy.JimbotStorage
import com.jimmy.classes.AggregationPeriod
import com.jimmy.classes.PointReason
import com.jimmy.roundTo
import kotlinx.datetime.*
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.IColumnType
import org.jetbrains.exposed.v1.core.IntegerColumnType
import org.jetbrains.exposed.v1.core.LongColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.math.ceil
import kotlin.time.Clock
import kotlin.time.Instant

object Points : ULongIdTable("points") {
	val player = reference("player", Players)
	val points = float("points")
	val reason = enumeration("reason", PointReason::class)
	val createdAt = timestamp("created_at").defaultExpression(CurrentTimestamp).index()
}

class Point(
	id: EntityID<ULong>
) : ULongEntity(id) {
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
data class PointDTO(
	val playerId: String,
	val points: Float,
	val reason: PointReason,
	val createdAt: Instant
)
class PointService(
	val database: Database
) {
	data class Award(
		val playerId: String,
		val points: Float,
		val reason: PointReason
	)
	data class ActivitySummary(
		val points: Map<PointReason, Float>,
		val total: Float,
		val penaltyLimit: Float,
		val isInactive: Boolean
	)
	data class PointRank(
		val playerName: String,
		val points: Float,
		val userId: ULong
	)
	data class PointSummary(
		val reason: PointReason,
		val points: Float
	)
	private data class ClanPlayer(
		val playerName: String,
		val userId: ULong
	)
	private data class PointSource(
		val query: String,
		val args: List<Pair<IColumnType<*>, Any?>>
	)

	suspend fun saveAwards(awards: List<Award>) =
		query {
			awards.filter { it.points != 0f }.forEach { award ->
				Point.new {
					player = Player.findById(award.playerId)!!
					points = award.points.roundTo(2)
					reason = award.reason
				}
			}
		}

	suspend fun addPoint(
		playerId: String,
		points: Float,
		reason: PointReason
	) = query {
		Point.new {
			player = Player.findById(playerId)!!
			this.points = points.roundTo(2)
			this.reason = reason
		}
	}

	suspend fun getPoints(playerId: String): Float = getPointsAllTime(playerId).sumOf { it.points.toDouble() }.toFloat()

	suspend fun getSummary(playerId: String): Map<PointReason, Float> = getPointsAllTime(playerId).associate { it.reason to it.points }

	suspend fun getActivitySummary(playerId: String): ActivitySummary {
		val pointsByReason = getSummary(playerId)
		val total = pointsByReason.values.sum()
		val penaltyLimit = JimbotStorage.data.points["penalty_limit"] ?: 0f
		return ActivitySummary(points = pointsByReason, total = total, penaltyLimit = penaltyLimit, isInactive = total <= penaltyLimit)
	}

	suspend fun getPointsForClan(
		clanTag: String,
		page: Int = 1,
		limit: Int = 10,
		before: Instant?,
		after: Instant?
	): List<PointRank> {
		val conditions = buildList {
			if (before != null) add("created_at < ?")
			if (after != null) add("created_at > ?")
		}
		val args = buildList {
			if (before != null) add(Points.createdAt.columnType to before)
			if (after != null) add(Points.createdAt.columnType to after)
		}
		val where = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
		return getPointRanks(clanTag, "SELECT player, points FROM points $where", args, page, limit)
	}

	suspend fun getPointsAllTime(playerId: String): List<PointSummary> =
		query {
			val results = mutableListOf<PointSummary>()
			exec(
				"""
				SELECT reason, SUM(points) AS total
				FROM (
				    SELECT reason, points FROM points WHERE player = ?
				    UNION ALL
				    SELECT reason, points FROM point_aggregates WHERE player = ?
				) AS combined
				GROUP BY reason
				""".trimIndent(),
				args = listOf(playerIdArgument(playerId), playerIdArgument(playerId))
			) { rs ->
				while (rs.next()) results += PointSummary(PointReason.entries[rs.getInt("reason")], rs.getFloat("total"))
			}
			results
		}

	suspend fun getPointsForMonth(
		playerId: String,
		year: Int,
		month: Int
	): List<PointSummary>? =
		query {
			val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
			if (month !in 1..12 || year > now.year || (year == now.year && month > now.month.number)) return@query null
			val periodStart = LocalDate(year, month, 1).atStartOfDayIn(TimeZone.UTC)
			val periodEnd = periodStart.plus(1, DateTimeUnit.MONTH, TimeZone.UTC)
			val results = mutableListOf<PointSummary>()
			val sql = if (year == now.year && month == now.month.number) {
				"SELECT reason, SUM(points) AS total FROM points WHERE player = ? AND created_at >= ? AND created_at < ? GROUP BY reason"
			} else {
				"SELECT reason, SUM(points) AS total FROM point_aggregates WHERE player = ? AND period = ? AND period_start = ? GROUP BY reason"
			}
			val args = if (year == now.year && month == now.month.number) {
				listOf(playerIdArgument(playerId), Points.createdAt.columnType to periodStart, Points.createdAt.columnType to periodEnd)
			} else {
				listOf(
					playerIdArgument(playerId),
					PointAggregates.period.columnType to AggregationPeriod.MONTH,
					PointAggregates.periodStart.columnType to periodStart
				)
			}
			exec(sql, args = args) { rs ->
				while (rs.next()) results += PointSummary(PointReason.entries[rs.getInt("reason")], rs.getFloat("total"))
			}
			results
		}

	suspend fun getPointsForYear(
		playerId: String,
		year: Int
	): List<PointSummary>? =
		query {
			val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
			if (year > now.year) return@query null
			val results = mutableListOf<PointSummary>()
			val sql: String
			val args: List<Pair<IColumnType<*>, Any?>>
			if (year < now.year) {
				sql = "SELECT reason, SUM(points) AS total FROM point_aggregates WHERE player = ? AND period = ? AND period_start = ? GROUP BY reason"
				args = listOf(
					playerIdArgument(playerId),
					PointAggregates.period.columnType to AggregationPeriod.YEAR,
					PointAggregates.periodStart.columnType to LocalDate(year, 1, 1).atStartOfDayIn(TimeZone.UTC)
				)
			} else {
				val yearStart = LocalDate(year, 1, 1).atStartOfDayIn(TimeZone.UTC)
				val currentMonthStart = LocalDate(now.year, now.month.number, 1).atStartOfDayIn(TimeZone.UTC)
				val nextMonthStart = currentMonthStart.plus(1, DateTimeUnit.MONTH, TimeZone.UTC)
				sql =
					"""
					SELECT reason, SUM(points) AS total
					FROM (
					    SELECT reason, points FROM point_aggregates
					    WHERE player = ? AND period = ? AND period_start >= ? AND period_start < ?
					    UNION ALL
					    SELECT reason, points FROM points
					    WHERE player = ? AND created_at >= ? AND created_at < ?
					) AS combined
					GROUP BY reason
					""".trimIndent()
				args = listOf(
					playerIdArgument(playerId),
					PointAggregates.period.columnType to AggregationPeriod.MONTH,
					PointAggregates.periodStart.columnType to yearStart,
					PointAggregates.periodStart.columnType to currentMonthStart,
					playerIdArgument(playerId),
					Points.createdAt.columnType to currentMonthStart,
					Points.createdAt.columnType to nextMonthStart
				)
			}
			exec(sql, args = args) { rs ->
				while (rs.next()) results += PointSummary(PointReason.entries[rs.getInt("reason")], rs.getFloat("total"))
			}
			results
		}

	suspend fun getPointsAllTimeRanks(
		clanTag: String,
		page: Int = 1,
		limit: Int = 10
	): List<PointRank> = getPointRanks(clanTag, "SELECT player, points FROM points UNION ALL SELECT player, points FROM point_aggregates", emptyList(), page, limit)

	suspend fun getPointsAllTimePageCountForClan(
		clanTag: String,
		pageSize: Int = 10
	): Int = getPointPageCount(clanTag, "SELECT player FROM points UNION ALL SELECT player FROM point_aggregates", emptyList(), pageSize)

	suspend fun getPointsForMonthRanks(
		clanTag: String,
		year: Int,
		month: Int,
		page: Int = 1,
		limit: Int = 10,
		before: Instant? = null,
		after: Instant? = null
	): List<PointRank>? {
		val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
		if (month !in 1..12 || year > now.year || (year == now.year && month > now.month.number)) return null
		val periodStart = LocalDate(year, month, 1).atStartOfDayIn(TimeZone.UTC)
		val periodEnd = periodStart.plus(1, DateTimeUnit.MONTH, TimeZone.UTC)
		if (year != now.year || month != now.month.number) {
			if (before != null || after != null) return null
			return getPointRanks(
				clanTag,
				"SELECT player, points FROM point_aggregates WHERE period = ? AND period_start = ?",
				listOf(PointAggregates.period.columnType to AggregationPeriod.MONTH, PointAggregates.periodStart.columnType to periodStart),
				page,
				limit
			)
		}
		val conditions = mutableListOf("created_at >= ?", "created_at < ?")
		val args = mutableListOf<Pair<IColumnType<*>, Any?>>(Points.createdAt.columnType to periodStart, Points.createdAt.columnType to periodEnd)
		if (after != null) {
			conditions += "created_at > ?"
			args += Points.createdAt.columnType to after
		}
		if (before != null) {
			conditions += "created_at < ?"
			args += Points.createdAt.columnType to before
		}
		return getPointRanks(clanTag, "SELECT player, points FROM points WHERE ${conditions.joinToString(" AND ")}", args, page, limit)
	}

	suspend fun getPointsForMonthPageCountForClan(
		clanTag: String,
		year: Int,
		month: Int,
		pageSize: Int = 10,
		before: Instant? = null,
		after: Instant? = null
	): Int? {
		val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
		if (month !in 1..12 || year > now.year || (year == now.year && month > now.month.number)) return null
		val periodStart = LocalDate(year, month, 1).atStartOfDayIn(TimeZone.UTC)
		val periodEnd = periodStart.plus(1, DateTimeUnit.MONTH, TimeZone.UTC)
		if (year != now.year || month != now.month.number) {
			if (before != null || after != null) return null
			return getPointPageCount(
				clanTag,
				"SELECT player FROM point_aggregates WHERE period = ? AND period_start = ?",
				listOf(PointAggregates.period.columnType to AggregationPeriod.MONTH, PointAggregates.periodStart.columnType to periodStart),
				pageSize
			)
		}
		val conditions = mutableListOf("created_at >= ?", "created_at < ?")
		val args = mutableListOf<Pair<IColumnType<*>, Any?>>(Points.createdAt.columnType to periodStart, Points.createdAt.columnType to periodEnd)
		if (after != null) {
			conditions += "created_at > ?"
			args += Points.createdAt.columnType to after
		}
		if (before != null) {
			conditions += "created_at < ?"
			args += Points.createdAt.columnType to before
		}
		return getPointPageCount(clanTag, "SELECT player FROM points WHERE ${conditions.joinToString(" AND ")}", args, pageSize)
	}

	suspend fun getPointsForYearRanks(
		clanTag: String,
		year: Int,
		page: Int = 1,
		limit: Int = 10,
		before: Instant? = null,
		after: Instant? = null
	): List<PointRank>? {
		val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
		if (year > now.year) return null
		val yearStart = LocalDate(year, 1, 1).atStartOfDayIn(TimeZone.UTC)
		val nextYearStart = LocalDate(year + 1, 1, 1).atStartOfDayIn(TimeZone.UTC)
		if (year < now.year) {
			if ((after != null && after >= yearStart) || (before != null && before < nextYearStart)) return null
			return getPointRanks(
				clanTag,
				"SELECT player, points FROM point_aggregates WHERE period = ? AND period_start = ?",
				listOf(PointAggregates.period.columnType to AggregationPeriod.YEAR, PointAggregates.periodStart.columnType to yearStart),
				page,
				limit
			)
		}
		val source = currentYearPointSource(yearStart, nextYearStart, now, after, before)
		return getPointRanks(clanTag, source.query, source.args, page, limit)
	}

	suspend fun getPointsForYearPageCountForClan(
		clanTag: String,
		year: Int,
		pageSize: Int = 10,
		before: Instant? = null,
		after: Instant? = null
	): Int? {
		val now = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
		if (year > now.year) return null
		val yearStart = LocalDate(year, 1, 1).atStartOfDayIn(TimeZone.UTC)
		val nextYearStart = LocalDate(year + 1, 1, 1).atStartOfDayIn(TimeZone.UTC)
		if (year < now.year) {
			if ((after != null && after >= yearStart) || (before != null && before < nextYearStart)) return null
			return getPointPageCount(
				clanTag,
				"SELECT player FROM point_aggregates WHERE period = ? AND period_start = ?",
				listOf(PointAggregates.period.columnType to AggregationPeriod.YEAR, PointAggregates.periodStart.columnType to yearStart),
				pageSize
			)
		}
		val source = currentYearPointSource(yearStart, nextYearStart, now, after, before)
		return getPointPageCount(clanTag, source.query, source.args, pageSize)
	}

	private suspend fun getPointRanks(
		clanTag: String,
		sourceQuery: String,
		sourceArgs: List<Pair<IColumnType<*>, Any?>>,
		page: Int,
		limit: Int
	): List<PointRank> =
		query {
			val safePage = page.coerceAtLeast(1)
			val safeLimit = limit.coerceAtLeast(1)
			val offset = (safePage - 1).toLong() * safeLimit
			val clanPlayers = (Players innerJoin Clans).select(Players.id, Players.name, Players.user).where { Clans.tag eq clanTag }.associate { row ->
				row[Players.id].value to ClanPlayer(row[Players.name], row[Players.user].value)
			}
			if (clanPlayers.isEmpty()) return@query emptyList()
			val playerIds = clanPlayers.keys.toList()
			val placeholders = playerIds.joinToString(", ") { "?" }
			val results = mutableListOf<PointRank>()
			exec(
				"""
				SELECT combined.player, SUM(combined.points) AS total
				FROM ($sourceQuery) AS combined
				WHERE combined.player IN ($placeholders)
				GROUP BY combined.player
				ORDER BY total DESC, combined.player
				LIMIT ?
				OFFSET ?
				""".trimIndent(),
				args = buildList {
					addAll(sourceArgs)
					addAll(
						playerIds.map {
							playerIdArgument(it)
						}
					)
					add(IntegerColumnType() to safeLimit)
					add(LongColumnType() to offset)
				}
			) { rs ->
				while (rs.next()) {
					val playerId = rs.getString("player")
					val player = clanPlayers[playerId] ?: continue
					results += PointRank(player.playerName, rs.getFloat("total"), player.userId)
				}
			}
			results
		}

	private suspend fun getPointPageCount(
		clanTag: String,
		sourceQuery: String,
		sourceArgs: List<Pair<IColumnType<*>, Any?>>,
		pageSize: Int
	): Int =
		query {
			val safePageSize = pageSize.coerceAtLeast(1)
			val clanPlayerIds = (Players innerJoin Clans).select(Players.id).where { Clans.tag eq clanTag }.map { it[Players.id].value }
			if (clanPlayerIds.isEmpty()) return@query 0
			val placeholders = clanPlayerIds.joinToString(", ") { "?" }
			var playerCount = 0L
			exec(
				"""
				SELECT COUNT(DISTINCT combined.player) AS total
				FROM ($sourceQuery) AS combined
				WHERE combined.player IN ($placeholders)
				""".trimIndent(),
				args = sourceArgs + clanPlayerIds.map(::playerIdArgument)
			) { rs ->
				if (rs.next()) playerCount = rs.getLong("total")
			}
			ceil(playerCount.toDouble() / safePageSize).toInt()
		}

	suspend fun getPointsPageCountForClan(
		clanTag: String,
		pageSize: Int = 10,
		before: Instant? = null,
		after: Instant? = null
	): Int {
		val conditions = buildList {
			if (before != null) add("created_at < ?")
			if (after != null) add("created_at > ?")
		}
		val args = buildList {
			if (before != null) add(Points.createdAt.columnType to before)
			if (after != null) add(Points.createdAt.columnType to after)
		}
		val where = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
		return getPointPageCount(clanTag, "SELECT player FROM points $where", args, pageSize)
	}

	private fun currentYearPointSource(
		yearStart: Instant,
		nextYearStart: Instant,
		today: LocalDate,
		after: Instant?,
		before: Instant?
	): PointSource {
		val currentMonthStart = LocalDate(today.year, today.month.number, 1).atStartOfDayIn(TimeZone.UTC)
		val aggregateStart = if (after == null || after < yearStart) {
			yearStart
		} else {
			val date = after.toLocalDateTime(TimeZone.UTC).date
			LocalDate(date.year, date.month.number, 1).atStartOfDayIn(TimeZone.UTC)
				.plus(1, DateTimeUnit.MONTH, TimeZone.UTC)
		}
		val aggregateEnd = if (before == null || before >= currentMonthStart) {
			currentMonthStart
		} else {
			val date = before.toLocalDateTime(TimeZone.UTC).date
			LocalDate(date.year, date.month.number, 1).atStartOfDayIn(TimeZone.UTC)
		}
		val rawConditions = buildList {
			add("created_at >= ?")
			add("created_at < ?")
			if (after != null) add("created_at > ?")
			if (before != null) add("created_at < ?")
		}
		val source =
			"""
			SELECT player, points FROM point_aggregates
			WHERE period = ? AND period_start >= ? AND period_start < ?
			UNION ALL
			SELECT player, points FROM points
			WHERE ${rawConditions.joinToString(" AND ")}
			""".trimIndent()
		val args = buildList {
			add(PointAggregates.period.columnType to AggregationPeriod.MONTH)
			add(PointAggregates.periodStart.columnType to aggregateStart)
			add(PointAggregates.periodStart.columnType to aggregateEnd)
			add(Points.createdAt.columnType to currentMonthStart)
			add(Points.createdAt.columnType to nextYearStart)
			if (after != null) add(Points.createdAt.columnType to after)
			if (before != null) add(Points.createdAt.columnType to before)
		}
		return PointSource(source, args)
	}

	private fun playerIdArgument(playerId: String): Pair<IColumnType<*>, Any?> =
		Players.id.columnType to EntityID(playerId, Players)

	private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}