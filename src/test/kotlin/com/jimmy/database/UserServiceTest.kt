package com.jimmy.database

import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.Database
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for UserService class.
 * These tests use an in-memory H2 database to test the UserService functionality.
 */
class UserServiceTest {
    private lateinit var database: Database
    private lateinit var userService: UserService

    @BeforeEach
    fun setUp() {
        // Initialize test database
        database = TestDatabaseFactory.init()
        
        // Create tables
        TestDatabaseFactory.createTables(database)
        
        // Initialize UserService with test database
        userService = UserService(database)
    }

    @AfterEach
    fun tearDown() {
        // Drop tables
        TestDatabaseFactory.dropTables(database)
    }

    @Test
    fun `test add user`() = runBlocking {
        // Create a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        
        // Add user to database
        val userId = userService.addUser(user)
        
        // Verify user was added
        assertEquals(user.id, userId)
        
        // Retrieve user from database
        val retrievedUser = userService.getUserById(userId)
        
        // Verify retrieved user matches original user
        assertNotNull(retrievedUser)
        assertEquals(user.id, retrievedUser.id)
        assertEquals(user.name, retrievedUser.name)
        assertEquals(UserStatus.NewMember, retrievedUser.status)
        assertTrue(retrievedUser.tags.isEmpty())
    }

    @Test
    fun `test approve user`() = runBlocking {
        // Create and add a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        userService.addUser(user)
        
        // Approve user with a tag
        val tag = "#ABC123"
        userService.approveUser(user.id, tag)
        
        // Retrieve user from database
        val retrievedUser = userService.getUserById(user.id)
        
        // Verify user was approved and tag was added
        assertNotNull(retrievedUser)
        assertEquals(UserStatus.Approved, retrievedUser.status)
        assertEquals(1, retrievedUser.tags.size)
        assertEquals(tag, retrievedUser.tags[0])
    }

    @Test
    fun `test add tag`() = runBlocking {
        // Create and add a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        userService.addUser(user)
        
        // Add a tag
        val tag = "ABC123"
        val result = userService.addTag(user.id, tag)
        
        // Verify tag was added
        assertTrue(result)
        
        // Retrieve user from database
        val retrievedUser = userService.getUserById(user.id)
        
        // Verify tag was added to user
        assertNotNull(retrievedUser)
        assertEquals(1, retrievedUser.tags.size)
        assertEquals("#$tag", retrievedUser.tags[0])
        
        // Try to add the same tag again
        val result2 = userService.addTag(user.id, tag)
        
        // Verify tag was not added again
        assertTrue(!result2)
        
        // Retrieve user from database again
        val retrievedUser2 = userService.getUserById(user.id)
        
        // Verify user still has only one tag
        assertNotNull(retrievedUser2)
        assertEquals(1, retrievedUser2.tags.size)
    }

    @Test
    fun `test remove tag`() = runBlocking {
        // Create and add a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        userService.addUser(user)
        
        // Add a tag
        val tag = "#ABC123"
        userService.addTag(user.id, tag)
        
        // Remove the tag
        val result = userService.removeTag(user.id, tag)
        
        // Verify tag was removed
        assertTrue(result)
        
        // Retrieve user from database
        val retrievedUser = userService.getUserById(user.id)
        
        // Verify user has no tags
        assertNotNull(retrievedUser)
        assertTrue(retrievedUser.tags.isEmpty())
    }

    @Test
    fun `test exit user`() = runBlocking {
        // Create and add a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        userService.addUser(user)
        
        // Exit user
        userService.exitUser(user.id)
        
        // Retrieve user from database
        val retrievedUser = userService.getUserById(user.id)
        
        // Verify user status was updated
        assertNotNull(retrievedUser)
        assertEquals(UserStatus.Exited, retrievedUser.status)
    }

    @Test
    fun `test delete user`() = runBlocking {
        // Create and add a test user
        val user = User(
            id = 123456789UL,
            name = "Test User"
        )
        userService.addUser(user)
        
        // Delete user
        userService.deleteUser(user.id)
        
        // Try to retrieve user from database
        val retrievedUser = userService.getUserById(user.id)
        
        // Verify user was deleted
        assertNull(retrievedUser)
    }
}