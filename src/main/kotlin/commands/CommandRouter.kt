package com.jimmy.commands

import com.jimmy.*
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
    private val bySlashName = modules.associateBy { "${it.root.n}:${it.sub.n}" }
    private val allModules = modules
    private val commandLogger = JimLogger.commandLogger

    suspend fun routeSlash(event: GuildChatInputCommandInteractionCreateEvent): ValidationResult {
        if (!JimbotStorage.env.isProduction && !event.interaction.user.roleIds.contains(roleAliasMap["tLead"]!!.sf)) return ValidationResult.deny(
            "You are not a Tech Lead, Only Tech Leads Can Run Commands Of The Dev Bot."
        )
        if (event.interaction.user.isBot) return ValidationResult.deny("Bots cannot use commands")
        val sub = (event.interaction.command as SubCommand).name.lowercase()
        val key = "${event.interaction.command.rootName.lowercase()}:${sub.lowercase()}"
        return bySlashName[key]?.validate(SlashCommandContext(event)) ?: ValidationResult.deny("Command not found")
    }

    suspend fun routeButton(event: ButtonInteractionCreateEvent): Boolean {
        if (!JimbotStorage.env.isProduction && !event.interaction.user.asMember(GUILD_ID).roleIds.contains(roleAliasMap["tLead"]!!.sf)) return false
        if (event.interaction.user.isBot) return false
        return allModules.any { it.onButton(ButtonContext(event)) }
    }

    suspend fun routeModal(event: ModalSubmitInteractionCreateEvent): Boolean {
        if (!JimbotStorage.env.isProduction && !event.interaction.user.asMember(GUILD_ID).roleIds.contains(roleAliasMap["tLead"]!!.sf)) return false
        if (event.interaction.user.isBot) return false
        return allModules.any { it.onModal(ModalContext(event)) }
    }

    suspend fun routeReaction(event: ReactionAddEvent): Boolean {
        return !event.getUser().isBot && allModules.any { it.onReaction(ReactionContext(event)) }
    }

    fun initialize(jimBot: Kord) {
        jimBot.on<GuildChatInputCommandInteractionCreateEvent> {
            commandLogger.info(
                "{}[{}]({}) /{}{} {}",
                interaction.user.username,
                interaction.user.id,
                interaction.channelId,
                interaction.command.rootName,
                (interaction.command as? SubCommand)?.let { " ${it.name}" } ?: "",
                interaction.command.options.entries.joinToString(" ") { "${it.key}:${it.value}" }
            )
            val result = routeSlash(this)
            if (!result.allowed) {
                interaction.respondEphemeral {
                    content = "An error occurred: ${result.reason}"
                }
            } else {
                result.module?.execute(SlashCommandContext(this))
            }
        }

        jimBot.on<ButtonInteractionCreateEvent> {
            val result = routeButton(this)
            if (!result) {
                interaction.respondEphemeral { content = "Button not found" }
            }
        }

        jimBot.on<ModalSubmitInteractionCreateEvent> {
            try {
                val result = routeModal(this)
                if (!result) {
                    interaction.respondEphemeral { content = "Modal not found" }
                }
            } catch (e: JimbotError) {
                interaction.respondEphemeral { content = e.message }
            }
        }

        jimBot.on<ReactionAddEvent> {
            val _ = routeReaction(this)
        }
    }
}
