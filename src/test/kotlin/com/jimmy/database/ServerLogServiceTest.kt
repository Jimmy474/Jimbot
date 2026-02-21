package com.jimmy.database

import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.Database
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests for ServerLogService class.
 * These tests use an in-memory H2 database and the TestServerLogService implementation.
 */
class ServerLogServiceTest {
    private lateinit var database: Database
    private lateinit var serverLogService: TestServerLogService

    @BeforeEach
    fun setUp() {
        // Initialize test database
        database = TestDatabaseFactory.init()
        
        // Create tables
        TestDatabaseFactory.createTables(database)
        
        // Initialize ServerLogService with test database
        serverLogService = TestServerLogService(database)
        serverLogService.init()
    }

    @AfterEach
    fun tearDown() {
        // Drop tables
        TestDatabaseFactory.dropTables(database)
    }

    @Test
    fun `test log user join`() = runBlocking {
        // Log a user join
        val userId = 123456789UL
        val authorizerId = 987654321UL
        val clanName = "Test Clan"
        
        val logId = serverLogService.logUserJoin(userId, clanName, authorizerId)
        
        // Verify log was created
        assertTrue(logId > 0)
        
        // Retrieve logs for user
        val logs = serverLogService.getServerLogsByUserId(userId)
        
        // Verify log was retrieved
        assertEquals(1, logs.size)
        assertEquals(userId, logs[0].userId)
        assertEquals(authorizerId, logs[0].authorizerId)
        assertEquals(ServerLogType.JOIN, logs[0].type)
        assertEquals(clanName, logs[0].notes)
    }

    @Test
    fun `test log user server join`() = runBlocking {
        // Log a user server join
        val userId = 123456789UL
        
        val logId = serverLogService.logUserServerJoin(userId)
        
        // Verify log was created
        assertTrue(logId > 0)
        
        // Retrieve logs for user
        val logs = serverLogService.getServerLogsByUserId(userId)
        
        // Verify log was retrieved
        assertEquals(1, logs.size)
        assertEquals(userId, logs[0].userId)
        assertEquals(ServerLogType.SERVER_JOIN, logs[0].type)
        assertEquals("Joined The Server", logs[0].notes)
    }

    @Test
    fun `test log user exit`() = runBlocking {
        // Log a user exit
        val userId = 123456789UL
        val authorizerId = 987654321UL
        val reason = "Test reason"
        
        val logId = serverLogService.logUserExit(userId, authorizerId, reason)
        
        // Verify log was created
        assertTrue(logId > 0)
        
        // Retrieve logs for user
        val logs = serverLogService.getServerLogsByUserId(userId)
        
        // Verify log was retrieved
        assertEquals(1, logs.size)
        assertEquals(userId, logs[0].userId)
        assertEquals(authorizerId, logs[0].authorizerId)
        assertEquals(ServerLogType.EXIT, logs[0].type)
        assertEquals(reason, logs[0].notes)
    }

    @Test
    fun `test log user server exit`() = runBlocking {
        // Log a user server exit
        val userId = 123456789UL
        val roles = "role1,role2,role3"
        val nickname = "Test Nickname"
        
        val logId = serverLogService.logUserServerExit(userId, roles, nickname)
        
        // Verify log was created
        assertTrue(logId > 0)
        
        // Retrieve logs for user
        val logs = serverLogService.getServerLogsByUserId(userId)
        
        // Verify log was retrieved
        assertEquals(1, logs.size)
        assertEquals(userId, logs[0].userId)
        assertEquals(ServerLogType.SERVER_EXIT, logs[0].type)
        assertEquals("Left The Server", logs[0].notes)
        assertEquals(roles, logs[0].roles)
        assertEquals(nickname, logs[0].nickname)
    }

    @Test
    fun `test get latest server log by user id`() = runBlocking {
        // Log multiple events for a user
        val userId = 123456789UL
        
        serverLogService.logUserServerJoin(userId)
        Thread.sleep(10) // Ensure timestamps are different
        serverLogService.logUserJoin(userId, "Test Clan", 987654321UL)
        Thread.sleep(10) // Ensure timestamps are different
        serverLogService.logUserExit(userId, 987654321UL, "Test reason")
        
        // Get latest log
        val latestLog = serverLogService.getLatestServerLogByUserId(userId)
        
        // Verify latest log is the exit log
        assertNotNull(latestLog)
        assertEquals(userId, latestLog.userId)
        assertEquals(ServerLogType.EXIT, latestLog.type)
    }

    @Test
    fun `test get latest server log by user id and type`() = runBlocking {
        // Log multiple events for a user
        val userId = 123456789UL
        
        serverLogService.logUserServerJoin(userId)
        Thread.sleep(10) // Ensure timestamps are different
        serverLogService.logUserJoin(userId, "Test Clan 1", 987654321UL)
        Thread.sleep(10) // Ensure timestamps are different
        serverLogService.logUserJoin(userId, "Test Clan 2", 987654321UL)
        
        // Get latest join log
        val latestJoinLog = serverLogService.getLatestServerLogByUserIdAndType(userId, ServerLogType.JOIN)
        
        // Verify latest join log is for Test Clan 2
        assertNotNull(latestJoinLog)
        assertEquals(userId, latestJoinLog.userId)
        assertEquals(ServerLogType.JOIN, latestJoinLog.type)
        assertEquals("Test Clan 2", latestJoinLog.notes)
    }

    @Test
    fun `test get server logs by user id and type`() = runBlocking {
        // Log multiple events for a user
        val userId = 123456789UL
        
        serverLogService.logUserServerJoin(userId)
        serverLogService.logUserJoin(userId, "Test Clan 1", 987654321UL)
        serverLogService.logUserJoin(userId, "Test Clan 2", 987654321UL)
        serverLogService.logUserExit(userId, 987654321UL, "Test reason")
        
        // Get all join logs
        val joinLogs = serverLogService.getServerLogsByUserIdAndType(userId, ServerLogType.JOIN)
        
        // Verify join logs
        assertEquals(2, joinLogs.size)
        assertTrue(joinLogs.all { it.type == ServerLogType.JOIN })
        assertTrue(joinLogs.any { it.notes == "Test Clan 1" })
        assertTrue(joinLogs.any { it.notes == "Test Clan 2" })
    }
}