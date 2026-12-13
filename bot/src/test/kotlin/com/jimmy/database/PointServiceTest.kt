package com.jimmy.database

import com.jimmy.classes.AggregationPeriod
import com.jimmy.classes.ClanTrackedIds
import com.jimmy.classes.PointReason
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import java.util.concurrent.atomic.AtomicInteger

class PointServiceTest {
    @Test
    fun savesRoundedAwardsAndConvertsPointDtos() = runTest {
        withFixture { database, service, fixture ->
            service.saveAwards(
                listOf(
                    PointService.Award(fixture.firstPlayer, 1.235f, PointReason.WAR_ATTACK),
                    PointService.Award(fixture.firstPlayer, -0.126f, PointReason.DONATIONS),
                    PointService.Award(fixture.firstPlayer, 0f, PointReason.CUSTOM),
                )
            )

            val savedPoints = suspendTransaction(db = database) {
                val points = Point.all().toList()
                val dto = points.first().toDTO()
                val copy = Point.new {
                    player = Player.findById(fixture.firstPlayer)!!
                    this.points = 0f
                    reason = PointReason.CUSTOM
                }
                copy.fromDTO(dto)
                assertEquals(dto, copy.toDTO())
                copy.delete()
                points.map { it.points to it.reason }
            }
            assertEquals(2, savedPoints.size)
            assertEquals(1.24f, savedPoints.single { it.second == PointReason.WAR_ATTACK }.first)
            assertEquals(-0.13f, savedPoints.single { it.second == PointReason.DONATIONS }.first)

            val summary = service.getPointsAllTime(fixture.firstPlayer).associate { it.reason to it.points }
            assertEquals(1.24f, summary[PointReason.WAR_ATTACK])
            assertEquals(-0.13f, summary[PointReason.DONATIONS])
        }
    }

    @Test
    fun readsAllTimeMonthAndYearSummariesAndRejectsUnavailablePeriods() = runTest {
        withFixture { database, service, fixture ->
            val today = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
            val oldYear = today.year - 1
            val oldMonthStart = LocalDate(oldYear, 5, 1).atStartOfDayIn(TimeZone.UTC)
            addAggregate(database, fixture.firstPlayer, 8f, PointReason.DONATIONS, AggregationPeriod.YEAR, LocalDate(oldYear, 1, 1).atStartOfDayIn(TimeZone.UTC))
            addAggregate(database, fixture.firstPlayer, 5f, PointReason.WAR_ATTACK, AggregationPeriod.MONTH, oldMonthStart)
            if (today.month.number > 1) {
                val previousMonth = LocalDate(today.year, today.month.number, 1).minus(1, DateTimeUnit.MONTH)
                addAggregate(
                    database,
                    fixture.firstPlayer,
                    2f,
                    PointReason.DONATIONS,
                    AggregationPeriod.MONTH,
                    previousMonth.atStartOfDayIn(TimeZone.UTC),
                )
            }
            addPoint(database, fixture.firstPlayer, 3f, PointReason.WAR_ATTACK, Clock.System.now())

            val allTime = service.getPointsAllTime(fixture.firstPlayer).associate { it.reason to it.points }
            assertEquals(8f + if (today.month.number > 1) 2f else 0f, allTime[PointReason.DONATIONS])
            assertEquals(8f, allTime[PointReason.WAR_ATTACK])
            assertEquals(16f + if (today.month.number > 1) 2f else 0f, service.getPoints(fixture.firstPlayer))

            val pastMonth = service.getPointsForMonth(fixture.firstPlayer, oldYear, 5)
            assertNotNull(pastMonth)
            assertEquals(5f, pastMonth.single { it.reason == PointReason.WAR_ATTACK }.points)
            val pastYear = service.getPointsForYear(fixture.firstPlayer, oldYear)
            assertNotNull(pastYear)
            assertEquals(8f, pastYear.single { it.reason == PointReason.DONATIONS }.points)

            val currentYear = service.getPointsForYear(fixture.firstPlayer, today.year).orEmpty().associate { it.reason to it.points }
            assertEquals(3f, currentYear[PointReason.WAR_ATTACK])
            assertEquals(if (today.month.number > 1) 2f else null, currentYear[PointReason.DONATIONS])
            assertNull(service.getPointsForMonth(fixture.firstPlayer, today.year, 0))
            assertNull(service.getPointsForMonth(fixture.firstPlayer, today.year + 1, 1))
            assertNull(service.getPointsForYear(fixture.firstPlayer, today.year + 1))
        }
    }

    @Test
    fun ranksAndCountsAreClanScopedAndPaginated() = runTest {
        withFixture { database, service, fixture ->
            addPoint(database, fixture.firstPlayer, 10f, PointReason.WAR_ATTACK, Clock.System.now())
            addPoint(database, fixture.secondPlayer, 5f, PointReason.WAR_ATTACK, Clock.System.now())
            addPoint(database, fixture.outsidePlayer, 100f, PointReason.WAR_ATTACK, Clock.System.now())
            val previousYear = Clock.System.now().toLocalDateTime(TimeZone.UTC).year - 1
            addAggregate(
                database,
                fixture.firstPlayer,
                2f,
                PointReason.WAR_ATTACK,
                AggregationPeriod.YEAR,
                LocalDate(previousYear, 1, 1).atStartOfDayIn(TimeZone.UTC),
            )

            val firstPage = service.getPointsAllTimeRanks(fixture.clanTag, page = 1, limit = 1)
            val secondPage = service.getPointsAllTimeRanks(fixture.clanTag, page = 2, limit = 1)
            assertEquals(listOf("Player One"), firstPage.map { it.playerName })
            assertEquals(12f, firstPage.single().points)
            assertEquals(listOf("Player Two"), secondPage.map { it.playerName })
            assertEquals(2, service.getPointsAllTimePageCountForClan(fixture.clanTag, pageSize = 1))

            assertEquals(2, service.getPointsPageCountForClan(fixture.clanTag, pageSize = 1))
            val filteredRanks = service.getPointsForClan(fixture.clanTag, before = null, after = null)
            assertEquals(listOf("Player One", "Player Two"), filteredRanks.map { it.playerName })
            assertEquals(2, service.getPointsPageCountForClan(fixture.clanTag, pageSize = 1, before = null, after = null))
            assertEquals(0, service.getPointsAllTimeRanks("#MISSING").size)
            assertEquals(0, service.getPointsAllTimePageCountForClan("#MISSING"))
        }
    }

    @Test
    fun currentYearRankAndPageCountUseExclusiveDateBoundaries() = runTest {
        withFixture { database, service, fixture ->
            val now = Clock.System.now()
            val firstBoundary = now - 30.seconds
            val includedAt = now - 20.seconds
            val secondBoundary = now - 10.seconds
            addPoint(database, fixture.firstPlayer, 1f, PointReason.WAR_ATTACK, firstBoundary)
            addPoint(database, fixture.secondPlayer, 2f, PointReason.WAR_ATTACK, includedAt)
            addPoint(database, fixture.firstPlayer, 4f, PointReason.WAR_ATTACK, secondBoundary)
            addPoint(database, fixture.outsidePlayer, 100f, PointReason.WAR_ATTACK, includedAt)

            val ranks = service.getPointsForYearRanks(
                fixture.clanTag,
                now.toLocalDateTime(TimeZone.UTC).year,
                before = secondBoundary,
                after = firstBoundary,
            )
            assertNotNull(ranks)
            assertEquals(listOf("Player Two"), ranks.map { it.playerName })
            assertEquals(2f, ranks.single().points)
            assertEquals(
                1,
                service.getPointsForYearPageCountForClan(
                    fixture.clanTag,
                    now.toLocalDateTime(TimeZone.UTC).year,
                    pageSize = 1,
                    before = secondBoundary,
                    after = firstBoundary,
                ),
            )

            val today = now.toLocalDateTime(TimeZone.UTC).date
            if (today.month.number > 1) {
                val previousMonth = LocalDate(today.year, today.month.number, 1).minus(1, DateTimeUnit.MONTH)
                val previousMonthStart = previousMonth.atStartOfDayIn(TimeZone.UTC)
                val currentMonthStart = LocalDate(today.year, today.month.number, 1).atStartOfDayIn(TimeZone.UTC)
                addAggregate(database, fixture.firstPlayer, 7f, PointReason.WAR_ATTACK, AggregationPeriod.MONTH, previousMonthStart)

                val completeMonthRanks = service.getPointsForYearRanks(
                    fixture.clanTag,
                    today.year,
                    before = currentMonthStart,
                    after = previousMonthStart - 1.seconds,
                )
                assertNotNull(completeMonthRanks)
                assertEquals(listOf("Player One"), completeMonthRanks.map { it.playerName })
                assertEquals(7f, completeMonthRanks.single().points)
                assertEquals(
                    1,
                    service.getPointsForYearPageCountForClan(
                        fixture.clanTag,
                        today.year,
                        pageSize = 1,
                        before = currentMonthStart,
                        after = previousMonthStart - 1.seconds,
                    ),
                )

                val partialMonthRanks = service.getPointsForYearRanks(
                    fixture.clanTag,
                    today.year,
                    before = currentMonthStart,
                    after = previousMonthStart,
                )
                assertNotNull(partialMonthRanks)
                assertTrue(partialMonthRanks.isEmpty())
            }
        }
    }

    @Test
    fun currentMonthRankAndPageCountUseExclusiveDateBoundaries() = runTest {
        withFixture { database, service, fixture ->
            val now = Clock.System.now()
            val firstBoundary = now - 30.seconds
            val includedAt = now - 20.seconds
            val secondBoundary = now - 10.seconds
            addPoint(database, fixture.firstPlayer, 1f, PointReason.WAR_ATTACK, firstBoundary)
            addPoint(database, fixture.secondPlayer, 2f, PointReason.WAR_ATTACK, includedAt)
            addPoint(database, fixture.firstPlayer, 4f, PointReason.WAR_ATTACK, secondBoundary)

            val year = now.toLocalDateTime(TimeZone.UTC).year
            val month = now.toLocalDateTime(TimeZone.UTC).month.number
            val ranks = service.getPointsForMonthRanks(
                fixture.clanTag,
                year,
                month,
                before = secondBoundary,
                after = firstBoundary,
            )
            assertNotNull(ranks)
            assertEquals(listOf("Player Two"), ranks.map { it.playerName })
            assertEquals(
                1,
                service.getPointsForMonthPageCountForClan(
                    fixture.clanTag,
                    year,
                    month,
                    pageSize = 1,
                    before = secondBoundary,
                    after = firstBoundary,
                ),
            )
        }
    }

    private suspend fun withFixture(block: suspend (Database, PointService, Fixture) -> Unit) {
        val database = Database.connect("jdbc:h2:mem:pointService${nextDatabaseId.incrementAndGet()};DB_CLOSE_DELAY=-1", driver = "org.h2.Driver")
        try {
            val fixture = createFixture(database)
            block(database, PointService(database), fixture)
        } finally {
            database.connector().close()
        }
    }

    private suspend fun createFixture(database: Database): Fixture {
        val fixture = Fixture()
        suspendTransaction(db = database) {
            SchemaUtils.create(Users, Clans, Players, Points, PointAggregates)
            val firstUser = User.new(100UL) {
                name = "first user"
                status = UserStatus.InClan
            }
            val secondUser = User.new(101UL) {
                name = "second user"
                status = UserStatus.InClan
            }
            val clan = newClan("#CLAN", firstUser)
            val otherClan = newClan("#OTHER", secondUser)
            createPlayer(fixture.firstPlayer, "Player One", firstUser, clan)
            createPlayer(fixture.secondPlayer, "Player Two", firstUser, clan)
            createPlayer(fixture.outsidePlayer, "Outside Player", secondUser, otherClan)
        }
        return fixture
    }

    private fun newClan(tag: String, leader: User): Clan = Clan.new {
        name = "Test Clan"
        abbreviation = "TEST"
        this.tag = tag
        this.leader = leader
        trackedIds = ClanTrackedIds(1UL, 2UL, 3UL, 4UL, 5UL, 6UL, 7UL, 8UL, 9UL, 10UL, 11UL, 12UL, 13UL, 14UL, 15UL, 16UL, 17UL, 18UL, 19UL)
    }

    private fun createPlayer(id: String, name: String, user: User, clan: Clan) {
        Player.new(id) {
            this.name = name
            this.user = user
            this.clan = clan
        }
    }

    private suspend fun addPoint(database: Database, playerId: String, value: Float, reason: PointReason, createdAt: Instant) {
        suspendTransaction(db = database) {
            Point.new {
                player = Player.findById(playerId)!!
                points = value
                this.reason = reason
                this.createdAt = createdAt
            }
        }
    }

    private suspend fun addAggregate(
        database: Database,
        playerId: String,
        value: Float,
        reason: PointReason,
        period: AggregationPeriod,
        periodStart: Instant,
    ) {
        suspendTransaction(db = database) {
            PointAggregate.new {
                player = Player.findById(playerId)!!
                points = value
                this.reason = reason
                this.period = period
                this.periodStart = periodStart
            }
        }
    }

    private data class Fixture(
        val firstPlayer: String = "#P1",
        val secondPlayer: String = "#P2",
        val outsidePlayer: String = "#OUT",
        val clanTag: String = "#CLAN",
    )

    private companion object {
        val nextDatabaseId = AtomicInteger()
    }
}