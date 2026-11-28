package com.jimmy.database

import com.jimmy.classes.PointReason
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.SqlLogger
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.statements.StatementContext
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class DatabaseQueryOptimizationTest {
    @Test
    fun playerAndUserReadsBatchRelatedEntities() = runTest {
        val [database, queryCounter] = newDatabase()
        try {
            val clanId = seedPlayers(database)

            queryCounter.reset()
            val players = PlayerService(database).getPlayers()
            assertEquals(4, players.size)
            assertEquals(3, players.first { it.id == "#P1" }.points.size)
            assertTrue(queryCounter.count() <= 4, "Expected a bounded set of player relation queries, got ${queryCounter.count()}")

            queryCounter.reset()
            val inClanPlayers = PlayerService(database).getPlayersByClanId(clanId)
            assertEquals(setOf("#P1", "#P2", "#P3"), inClanPlayers.map { it.id }.toSet())
            assertTrue(queryCounter.count() <= 4, "Expected a bounded set of filtered player relation queries, got ${queryCounter.count()}")

            queryCounter.reset()
            val user = UserService(database).getUserById(100UL)
            assertNotNull(user)
            assertEquals(setOf("#P1", "#P2"), user.players.map { it.id }.toSet())
            assertTrue(queryCounter.count() <= 4, "Expected a bounded set of user relation queries, got ${queryCounter.count()}")
        } finally {
            database.connector().close()
        }
    }

    @Test
    fun clanReadsBatchLeaderPlayersAndTheirPoints() = runTest {
        val [database, queryCounter] = newDatabase()
        try {
            val clanId = seedPlayers(database)

            queryCounter.reset()
            val clans = ClanService(database).getAllClans()
            assertEquals(1, clans.size)
            (val leader, val players) = clans.single()
            assertEquals(100UL, leader.id)
            assertEquals(setOf("#P1", "#P2"), leader.players.map { it.id }.toSet())
            assertEquals(setOf("#P1", "#P2", "#P3", "#P4"), players.map { it.id }.toSet())
            assertEquals(3, leader.players.first { it.id == "#P1" }.points.size)
            assertTrue(queryCounter.count() <= 7, "Expected a bounded set of nested clan relation queries, got ${queryCounter.count()}")

            queryCounter.reset()
            assertNull(ClanService(database).getClanById(clanId + 100UL))
        } finally {
            database.connector().close()
        }
    }

    @Test
    fun pointAggregatesAndPruningRunInSql() = runTest {
        val [database, queryCounter] = newDatabase()
        try {
            seedPlayers(database)
            val pointService = PointService(database)

            queryCounter.reset()
            assertEquals(9f, pointService.getPoints("#P1"))
            assertEquals(1, queryCounter.count())

            queryCounter.reset()
            assertEquals(mapOf(PointReason.WAR_ATTACK to 7f, PointReason.DONATIONS to 2f), pointService.getSummary("#P1"))
            assertEquals(1, queryCounter.count())

            queryCounter.reset()
            pointService.pruneOlderThan(5)
            assertEquals(1, queryCounter.count())

            queryCounter.reset()
            assertEquals(6f, pointService.getPoints("#P1"))
            assertEquals(1, queryCounter.count())
            assertEquals(0f, pointService.getPoints("#MISSING"))
            assertTrue(pointService.getSummary("#MISSING").isEmpty())
        } finally {
            database.connector().close()
        }
    }

    @Test
    fun serverLogReadsFilterAndSelectLatestInSql() = runTest {
        val [database, queryCounter] = newDatabase()
        try {
            val service = ServerLogService(database)
            val userId = 200UL
            suspendTransaction(db = database) {
                SchemaUtils.create(Users, Clans, Players, Points, ServerLogs)
                ServerLog.new {
                    this.userId = userId
                    type = ServerLogType.JOIN
                    timestamp = Instant.parse("2025-01-01T00:00:00Z")
                    notes = "older join"
                }
                ServerLog.new {
                    this.userId = userId
                    type = ServerLogType.EXIT
                    timestamp = Instant.parse("2025-01-02T00:00:00Z")
                    notes = "exit"
                }
                ServerLog.new {
                    this.userId = userId
                    type = ServerLogType.JOIN
                    timestamp = Instant.parse("2025-01-03T00:00:00Z")
                    notes = "newer join"
                }
            }

            queryCounter.reset()
            assertEquals("newer join", service.getLatestServerLogByUserId(userId)?.notes)
            assertEquals(1, queryCounter.count())

            queryCounter.reset()
            assertEquals("newer join", service.getLatestServerLogByUserIdAndType(userId, ServerLogType.JOIN)?.notes)
            assertEquals(1, queryCounter.count())

            queryCounter.reset()
            val joins = service.getServerLogsByUserIdAndType(userId, ServerLogType.JOIN)
            assertEquals(2, joins.size)
            assertTrue(joins.all { it.type == ServerLogType.JOIN })
            assertEquals(1, queryCounter.count())
            assertNull(service.getLatestServerLogByUserId(999UL))
        } finally {
            database.connector().close()
        }
    }

    private suspend fun seedPlayers(database: Database): ULong {
        var clanId = 0UL
        suspendTransaction(db = database) {
            SchemaUtils.create(Users, Clans, Players, Points, ServerLogs)
            val leader = User.new(100UL) {
                name = "leader"
                status = UserStatus.InClan
            }
            val secondUser = User.new(101UL) {
                name = "second"
                status = UserStatus.InClan
            }
            val newMember = User.new(102UL) {
                name = "new member"
                status = UserStatus.NewMember
            }
            val clan = createClan(leader)
            clanId = clan.id.value

            val playerRows = listOf(
                "#P1" to leader,
                "#P2" to leader,
                "#P3" to secondUser,
                "#P4" to newMember,
            )
            playerRows.forEachIndexed { index, [tag, user] ->
                val player = Player.new(tag) {
                    name = "Player $index"
                    this.user = user
                    this.clan = clan
                }
                if (tag == "#P1") {
                    Point.new {
                        this.player = player
                        points = 4f
                        reason = PointReason.WAR_ATTACK
                        createdAt = Clock.System.now()
                    }
                    Point.new {
                        this.player = player
                        points = 2f
                        reason = PointReason.DONATIONS
                        createdAt = Clock.System.now()
                    }
                    Point.new {
                        this.player = player
                        points = 3f
                        reason = PointReason.WAR_ATTACK
                        createdAt = Clock.System.now().minus(10.days)
                    }
                } else {
                    Point.new {
                        this.player = player
                        points = 1f
                        reason = PointReason.WAR_ATTACK
                    }
                }
            }
        }
        return clanId
    }

    private fun createClan(leader: User): Clan = Clan.new {
        name = "Test Clan"
        abbreviation = "TEST"
        tag = "#CLAN"
        this.leader = leader
        mainRole = 1UL
        staffRole = 2UL
        repRole = 3UL
        category = 4UL
        announcementChannel = 5UL
        staffChannel = 6UL
        chatChannel = 7UL
        clanCapitalChatChannel = 8UL
        botSpamChannel = 9UL
        donationsLogChannel = 10UL
        donationSummaryChannel = 11UL
        warLogChannel = 12UL
        clanLogChannel = 13UL
        feedChannel = 14UL
        capitalGoldTrackerChannel = 15UL
        clanGamesChannel = 16UL
        voiceChannel = 17UL
        repTalkChannel = 18UL
    }

    private fun newDatabase(): Pair<Database, QueryCounter> {
        val queryCounter = QueryCounter()
        val database = Database.connect(
            url = "jdbc:h2:mem:databaseOptimization${nextDatabaseId++};DB_CLOSE_DELAY=-1",
            driver = "org.h2.Driver",
            databaseConfig = DatabaseConfig { sqlLogger = queryCounter },
        )
        return database to queryCounter
    }

    private class QueryCounter : SqlLogger {
        private val queries = AtomicInteger()

        override fun log(context: StatementContext, transaction: Transaction) {
            queries.incrementAndGet()
        }

        fun count(): Int = queries.get()

        fun reset() {
            queries.set(0)
        }
    }

    private companion object {
        var nextDatabaseId = 0
    }
}
