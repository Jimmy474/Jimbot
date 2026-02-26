package com.jimmy.commands

import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandRouterTest {

    @Test
    fun `routeSlash executes matching module when validation passes`() = runTest {
        val module = mockk<CommandModule>()
        every { module.root } returns "help"
        every { module.sub } returns "listallcommands"
        coEvery { module.validate(any()) } returns ValidationResult.ok()
        coEvery { module.execute(any()) } returns Unit

        val router = CommandRouter(listOf(module))
        val event = slashEvent(root = "help", sub = "listallcommands")

        val handled = router.routeSlash(event)

        assertEquals(module, handled)
        coVerify(exactly = 1) { module.validate(any()) }
        coVerify(exactly = 1) { module.execute(any()) }
    }

    @Test
    fun `routeSlash skips execute when validation fails`() = runTest {
        val module = mockk<CommandModule>()
        every { module.root } returns "help"
        every { module.sub } returns "listallcommands"
        coEvery { module.validate(any()) } returns ValidationResult.deny("no")
        coEvery { module.execute(any()) } returns Unit

        val router = CommandRouter(listOf(module))
        val event = slashEvent(root = "help", sub = "listallcommands")

        val handled = router.routeSlash(event)

        assertNull(handled)
        coVerify(exactly = 1) { module.validate(any()) }
        coVerify(exactly = 0) { module.execute(any()) }
    }

    @Test
    fun `routeSlash returns null when subcommand is missing`() = runTest {
        val module = mockk<CommandModule>()
        every { module.root } returns "help"
        every { module.sub } returns "listallcommands"

        val router = CommandRouter(listOf(module))
        val event = slashEvent(root = "help", sub = null)

        val handled = router.routeSlash(event)

        assertNull(handled)
    }

    @Test
    fun `routeSlash returns null when command is unregistered`() = runTest {
        val module = mockk<CommandModule>()
        every { module.root } returns "help"
        every { module.sub } returns "listallcommands"

        val router = CommandRouter(listOf(module))
        val event = slashEvent(root = "sync", sub = "syncpost")

        val handled = router.routeSlash(event)

        assertNull(handled)
    }

    @Test
    fun `routeButton returns true when any module handles event`() = runTest {
        val first = mockk<CommandModule>()
        val second = mockk<CommandModule>()
        every { first.root } returns "a"
        every { first.sub } returns "b"
        every { second.root } returns "c"
        every { second.sub } returns "d"

        coEvery { first.onButton(any()) } returns false
        coEvery { second.onButton(any()) } returns true

        val router = CommandRouter(listOf(first, second))

        assertTrue(router.routeButton(mockk<ButtonInteractionCreateEvent>()))
    }

    @Test
    fun `routeModal returns false when no module handles event`() = runTest {
        val module = mockk<CommandModule>()
        every { module.root } returns "a"
        every { module.sub } returns "b"
        coEvery { module.onModal(any()) } returns false

        val router = CommandRouter(listOf(module))

        assertFalse(router.routeModal(mockk<ModalSubmitInteractionCreateEvent>()))
    }

    @Test
    fun `routeReaction returns true when first module handles event`() = runTest {
        val first = mockk<CommandModule>()
        val second = mockk<CommandModule>()
        every { first.root } returns "a"
        every { first.sub } returns "b"
        every { second.root } returns "c"
        every { second.sub } returns "d"

        coEvery { first.onReaction(any()) } returns true
        coEvery { second.onReaction(any()) } returns false

        val router = CommandRouter(listOf(first, second))

        assertTrue(router.routeReaction(mockk<ReactionAddEvent>()))
        coVerify(exactly = 1) { first.onReaction(any()) }
        coVerify(exactly = 0) { second.onReaction(any()) }
    }

    private fun slashEvent(root: String, sub: String?): GuildChatInputCommandInteractionCreateEvent {
        val command = mockk<ChatInputCommandInteraction>()
        every { command.rootName } returns root
        every { command.invokedSubcommandName } returns sub

        val interaction = mockk<dev.kord.core.entity.interaction.GuildChatInputCommandInteraction>()
        every { interaction.command } returns command

        val event = mockk<GuildChatInputCommandInteractionCreateEvent>()
        every { event.interaction } returns interaction

        return event
    }
}
