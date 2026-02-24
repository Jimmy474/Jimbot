package com.jimmy.commands

import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent
import dev.kord.core.on

/**
 * Dispatches interactions to a module so each command is self-contained.
 */
class CommandRouter(
    val modules: List<CommandModule>,
) {
    private val bySlashName = modules.associateBy { "${it.root}:${it.sub}" }
    private val allModules = modules

    suspend fun routeSlash(event: GuildChatInputCommandInteractionCreateEvent): CommandModule? {
        if (event.interaction.user.isBot) return null
        val sub = (event.interaction.command as SubCommand).name.lowercase()
        val key = "${event.interaction.command.rootName.lowercase()}:${sub.lowercase()}"
        val module = bySlashName[key] ?: return null

        val validation = module.validate(SlashCommandContext(event))
        if (!validation.allowed) return null

        module.execute(SlashCommandContext(event))
        return module
    }

    suspend fun routeButton(event: ButtonInteractionCreateEvent): Boolean {
        if (event.interaction.user.isBot) return false
        return allModules.any { it.onButton(ButtonContext(event)) }
    }

    suspend fun routeModal(event: ModalSubmitInteractionCreateEvent): Boolean {
        if (event.interaction.user.isBot) return false
        return allModules.any { it.onModal(ModalContext(event)) }
    }

    suspend fun routeReaction(event: ReactionAddEvent): Boolean {
        if (event.getUser().isBot) return false
        return allModules.any { it.onReaction(ReactionContext(event)) }
    }

    fun initialize(jimBot: Kord) {
        jimBot.on<GuildChatInputCommandInteractionCreateEvent> {
            val module = routeSlash(this)
            if (module == null) {
                interaction.respondEphemeral { content = "Command not found" }
            }
        }

        jimBot.on<ButtonInteractionCreateEvent> {
            val result = routeButton(this)
            if (!result) {
                interaction.respondEphemeral { content = "Button not found" }
            }
        }

        jimBot.on<ModalSubmitInteractionCreateEvent> {
            val result = routeModal(this)
            if (!result) {
                interaction.respondEphemeral { content = "Modal not found" }
            }
        }

        jimBot.on<ReactionAddEvent> {
            val _ = routeReaction(this)
        }
    }
}
