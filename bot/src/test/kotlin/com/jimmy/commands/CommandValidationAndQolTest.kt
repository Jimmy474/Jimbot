package com.jimmy.commands

import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.CommandType
import dev.kord.core.entity.interaction.GuildChatInputCommandInteraction
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommandValidationAndQolTest {

    private class TestCommand(
        override val root: CommandType = CommandType.Management,
        override val description: String = "Test Command",
        override val arguments: List<Argument> = listOf(
            Argument(ArgumentType.Color, optional = false, name = "color"),
            Argument(ArgumentType.PlayerTag, optional = true, name = "tag")
        )
    ) : CommandModule() {
        override suspend fun execute(context: SlashCommandContext) {}
    }

    @Test
    fun testValidationMissingRequiredArgument() {
        val command = TestCommand()
        val mockEvent = mockk<GuildChatInputCommandInteractionCreateEvent>()
        val mockInteraction = mockk<GuildChatInputCommandInteraction>()
        val mockSubCommand = mockk<SubCommand>()

        every { mockEvent.interaction } returns mockInteraction
        every { mockInteraction.command } returns mockSubCommand
        every { mockSubCommand.options } returns emptyMap()
        every { mockInteraction.command.options } returns emptyMap()
        every { mockInteraction.command.strings } returns emptyMap()
        every { mockInteraction.command.integers } returns emptyMap()

        (val allowed, val reason) = CommandValidator.validateArguments(command, mockEvent)
        assertFalse(allowed, "Validation should fail when required argument is missing")
        assertEquals(true, reason?.contains("Missing required argument"))
    }

    @Test
    fun testValidationInvalidColorFormat() {
        val command = TestCommand()
        val mockEvent = mockk<GuildChatInputCommandInteractionCreateEvent>()
        val mockInteraction = mockk<GuildChatInputCommandInteraction>()
        val mockSubCommand = mockk<SubCommand>()

        val optionsMap = mapOf("color" to mockk<dev.kord.core.entity.interaction.OptionValue<*>>())
        val stringsMap = mapOf("color" to "invalid-hex")

        every { mockEvent.interaction } returns mockInteraction
        every { mockInteraction.command } returns mockSubCommand
        every { mockSubCommand.options } returns optionsMap
        every { mockInteraction.command.options } returns optionsMap
        every { mockInteraction.command.strings } returns stringsMap
        every { mockInteraction.command.integers } returns emptyMap()

        val result = CommandValidator.validateArguments(command, mockEvent)
        assertFalse(result.allowed, "Validation should fail for invalid hex color format")
        assertEquals(result.reason?.contains("Invalid hex color format"), true)
    }

    @Test
    fun testValidationValidArguments() {
        val command = TestCommand()
        val mockEvent = mockk<GuildChatInputCommandInteractionCreateEvent>()
        val mockInteraction = mockk<GuildChatInputCommandInteraction>()
        val mockSubCommand = mockk<SubCommand>()

        val optionsMap = mapOf("color" to mockk<dev.kord.core.entity.interaction.OptionValue<*>>())
        val stringsMap = mapOf("color" to "#478500")

        every { mockEvent.interaction } returns mockInteraction
        every { mockInteraction.command } returns mockSubCommand
        every { mockSubCommand.options } returns optionsMap
        every { mockInteraction.command.options } returns optionsMap
        every { mockInteraction.command.strings } returns stringsMap
        every { mockInteraction.command.integers } returns emptyMap()

        val result = CommandValidator.validateArguments(command, mockEvent)
        assertTrue(result.allowed, "Validation should pass with valid arguments")
    }
}
