package com.jimmy.commands

import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent

/**
 * Dispatches interactions to a module so each command is self-contained.
 */
class CommandRouter(
    modules: List<CommandModule>,
) {
    private val bySlashName = modules.associateBy { "${it.root}:${it.sub}" }
    private val allModules = modules

    suspend fun routeSlash(event: GuildChatInputCommandInteractionCreateEvent): CommandModule? {
        val sub = event.interaction.command.invokedSubcommandName ?: return null
        val key = "${event.interaction.command.rootName.lowercase()}:${sub.lowercase()}"
        val module = bySlashName[key] ?: return null

        val validation = module.validate(SlashCommandContext(event))
        if (!validation.allowed) return null

        module.execute(SlashCommandContext(event))
        return module
    }

    suspend fun routeButton(event: ButtonInteractionCreateEvent): Boolean {
        return allModules.any { it.onButton(ButtonContext(event)) }
    }

    suspend fun routeModal(event: ModalSubmitInteractionCreateEvent): Boolean {
        return allModules.any { it.onModal(ModalContext(event)) }
    }

    suspend fun routeReaction(event: ReactionAddEvent): Boolean {
        return allModules.any { it.onReaction(ReactionContext(event)) }
    }
}
