package com.jimmy

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Tests for command parsing functionality.
 * These tests use a simplified version of the slash command parsing function that doesn't depend on Discord objects.
 */
class CommandParsingTest {

    // Mock enums and classes for testing
    enum class ArgumentType {
        User, Role, Timestamp, Clan, Command, SubCommand, Bool, Count, PlayerTag;

        val exs: List<String>
            get() = when (this) {
                Clan -> listOf("LL", "LC", "BK")
                Bool -> listOf("y", "Y", "1", "n", "N", "0")
                else -> emptyList()
            }
    }

    enum class CommandType {
        Help, Recruitment, Leadership, Clan, Player, Sync
    }

    enum class SubCommandType {
        ListAllCommands, ListGroupsCommands, SubCommand, Hello, Wel, C, SyncPost
    }

    data class Argument(
        val type: ArgumentType,
        val optional: Boolean = true
    )

    data class JimbotSubCommand(
        val subCommandType: SubCommandType,
        val arguments: List<Argument> = emptyList()
    ) {
        val description: String get() = "Mock Description"
        fun getCommand(): String = "/${subCommandType.name.lowercase()}"
    }

    data class JimbotCommand(
        val commandType: CommandType,
        val commands: List<JimbotSubCommand>
    ) {
        val description: String get() = "Mock Description"
    }

    // Mock command data for testing
    private val mockTopCommands = listOf(
        JimbotCommand(
            CommandType.Help,
            listOf(
                JimbotSubCommand(
                    SubCommandType.ListAllCommands
                ),
                JimbotSubCommand(
                    SubCommandType.ListGroupsCommands,
                    listOf(Argument(ArgumentType.Command, false))
                ),
                JimbotSubCommand(
                    SubCommandType.SubCommand,
                    listOf(Argument(ArgumentType.SubCommand, false))
                )
            )
        ),
        JimbotCommand(
            CommandType.Recruitment,
            listOf(
                JimbotSubCommand(
                    SubCommandType.Hello,
                    listOf(Argument(ArgumentType.User))
                ),
                JimbotSubCommand(
                    SubCommandType.Wel,
                    listOf(Argument(ArgumentType.Count))
                ),
                JimbotSubCommand(
                    SubCommandType.C,
                    listOf(Argument(ArgumentType.PlayerTag, false))
                )
            )
        ),
        JimbotCommand(
            CommandType.Sync,
            listOf(
                JimbotSubCommand(
                    SubCommandType.SyncPost,
                    listOf(Argument(ArgumentType.Timestamp, false))
                )
            )
        )
    )

    /**
     * A simplified version of the slash command parsing function for testing.
     * This version doesn't depend on Discord objects and doesn't create error embeds.
     * 
     * @param subCommandType The sub-command type
     * @param content The message content
     * @param authorId The ID of the message author (for default User argument)
     * @return A map of argument types to their parsed values, or null if there was an error
     */
    private fun testSlashCommandParse(subCommandType: SubCommandType, content: String, authorId: ULong = 123456789UL): Map<ArgumentType, Any>? {
        val subCommand = mockTopCommands.flatMap { it.commands }.firstOrNull { it.subCommandType == subCommandType } ?: return null

        val commandPrefix = subCommand.getCommand()
        if (!content.startsWith(commandPrefix)) return null

        val inputParts = content.removePrefix(commandPrefix).trim().split(Regex("\\s+")).filter { it.isNotBlank() }

        val requiredArgs = subCommand.arguments.filter { !it.optional }
        if (inputParts.size < requiredArgs.size) {
            return null
        }

        val result = mutableMapOf<ArgumentType, Any>()

        subCommand.arguments.forEachIndexed { index, arg ->
            val argValue = if (index < inputParts.size) inputParts[index] else null

            if (argValue == null && !arg.optional) {
                return null
            }

            if (argValue == null && arg.optional) {
                val defaultValue = when (arg.type) {
                    ArgumentType.User -> authorId
                    ArgumentType.Command -> "*"
                    ArgumentType.Count -> 1
                    ArgumentType.Bool -> "n"
                    else -> null
                }

                if (defaultValue != null) {
                    result[arg.type] = defaultValue
                }
                return@forEachIndexed
            }

            when (arg.type) {
                ArgumentType.User -> {
                    val id = argValue!!.trim().removePrefix("<@").removeSuffix(">").toULongOrNull()
                    if (id == null) {
                        return null
                    }
                    result[arg.type] = id
                }
                ArgumentType.Role -> {
                    val id = argValue!!.trim().removePrefix("<@&").removeSuffix(">").toULongOrNull()
                    if (id == null) {
                        return null
                    }
                    result[arg.type] = id
                }
                ArgumentType.Timestamp -> {
                    val timestamp = argValue!!.toLongOrNull()
                    if (timestamp == null) {
                        return null
                    }
                    result[arg.type] = timestamp
                }
                ArgumentType.Clan -> {
                    if (!arg.type.exs.contains(argValue!!.uppercase())) {
                        return null
                    }
                    result[arg.type] = argValue.uppercase()
                }
                ArgumentType.Command -> {
                    if (argValue != "*" && mockTopCommands.none { it.commandType.name.equals(argValue!!, ignoreCase = true) }) {
                        return null
                    }
                    result[arg.type] = argValue!!
                }
                ArgumentType.SubCommand -> {
                    if (argValue != "*" && mockTopCommands.flatMap { it.commands }.none { it.subCommandType.name.equals(argValue!!, ignoreCase = true) }) {
                        return null
                    }
                    result[arg.type] = argValue!!
                }
                ArgumentType.Bool -> {
                    if (!arg.type.exs.contains(argValue!!)) {
                        return null
                    }
                    result[arg.type] = argValue in listOf("y", "Y", "1")
                }
                ArgumentType.Count -> {
                    val count = argValue!!.toIntOrNull()
                    if (count == null || count < 1 || count > 5) {
                        return null
                    }
                    result[arg.type] = count
                }
                ArgumentType.PlayerTag -> {
                    if (!argValue!!.startsWith("#") || !argValue.substring(1).all { it.isLetterOrDigit() }) {
                        return null
                    }
                    result[arg.type] = argValue
                }
            }
        }

        return result
    }

    @Test
    fun `test listallcommands command with no arguments`() {
        val result = testSlashCommandParse(SubCommandType.ListAllCommands, "/listallcommands")

        assertNotNull(result)
        assertEquals(0, result.size)
    }

    @Test
    fun `test listgroupscommands command with command argument`() {
        val result = testSlashCommandParse(SubCommandType.ListGroupsCommands, "/listgroupscommands recruitment")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals("recruitment", result[ArgumentType.Command])
    }

    @Test
    fun `test hello command with no arguments`() {
        val authorId = 123456789UL
        val result = testSlashCommandParse(SubCommandType.Hello, "/hello", authorId)

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(authorId, result[ArgumentType.User])
    }

    @Test
    fun `test hello command with user mention`() {
        val userId = 987654321UL
        val result = testSlashCommandParse(SubCommandType.Hello, "/hello <@$userId>")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(userId, result[ArgumentType.User])
    }

    @Test
    fun `test hello command with user ID`() {
        val userId = 987654321UL
        val result = testSlashCommandParse(SubCommandType.Hello, "/hello $userId")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(userId, result[ArgumentType.User])
    }

    @Test
    fun `test hello command with invalid user`() {
        val result = testSlashCommandParse(SubCommandType.Hello, "/hello invalidUser")

        assertNull(result)
    }

    @Test
    fun `test wel command with count`() {
        val result = testSlashCommandParse(SubCommandType.Wel, "/wel 3")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(3, result[ArgumentType.Count])
    }

    @Test
    fun `test wel command with invalid count`() {
        val result = testSlashCommandParse(SubCommandType.Wel, "/wel 10")

        assertNull(result)
    }

    @Test
    fun `test c command with player tag`() {
        val tag = "#ABC123DEF"
        val result = testSlashCommandParse(SubCommandType.C, "/c $tag")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(tag, result[ArgumentType.PlayerTag])
    }

    @Test
    fun `test c command with invalid player tag`() {
        val result = testSlashCommandParse(SubCommandType.C, "/c ABC123DEF")

        assertNull(result)
    }

    @Test
    fun `test syncpost command with timestamp`() {
        val timestamp = 1625097600L
        val result = testSlashCommandParse(SubCommandType.SyncPost, "/syncpost $timestamp")

        assertNotNull(result)
        assertEquals(1, result.size)
        assertEquals(timestamp, result[ArgumentType.Timestamp])
    }

    @Test
    fun `test syncpost command with invalid timestamp`() {
        val result = testSlashCommandParse(SubCommandType.SyncPost, "/syncpost invalidTimestamp")

        assertNull(result)
    }
}
