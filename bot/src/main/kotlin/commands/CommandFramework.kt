package com.jimmy.commands

import com.jimmy.classes.Argument
import com.jimmy.classes.CommandType
import com.jimmy.classes.JimLogger
import dev.kord.common.entity.Snowflake
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent

abstract class CommandModule {

    val log = JimLogger.getLogger(this::class.java)
    val name: String get() = this::class.simpleName?.lowercase() ?: "unknown"

    abstract val root: CommandType

    open val allowedRoles: Set<Snowflake> get() = emptySet()
    open val bannedRoles: Set<Snowflake> get() = emptySet()

    open val allowedChannels: Set<Snowflake> get() = emptySet()
    open val bannedChannels: Set<Snowflake> get() = emptySet()

    open val arguments: List<Argument> get() = emptyList()

    val command: String get() = "/$name"
    val syntax: String get() = "$command " + arguments.joinToString(" ") { it.syntax }

    abstract val description: String

    suspend fun validate(context: SlashCommandContext): ValidationResult {
        val roles = context.event.interaction.user.roleIds
        return when {
            context.event.interaction.user.isBot -> ValidationResult.deny("Bots cannot use this command")
            context.event.interaction.user.isOwner() -> ValidationResult.ok(this)
            allowedRoles.isNotEmpty() && roles.intersect(allowedRoles)
                .isEmpty() -> ValidationResult.deny("You are not allowed to use this command")

            bannedRoles.isNotEmpty() && roles.intersect(bannedRoles)
                .isNotEmpty() -> ValidationResult.deny("You are not allowed to use this command")

            allowedChannels.isNotEmpty() && context.event.interaction.channelId !in allowedChannels -> ValidationResult.deny(
                "You are not allowed to use this command in this channel"
            )

            bannedChannels.isNotEmpty() && context.event.interaction.channelId in bannedChannels -> ValidationResult.deny(
                "You are not allowed to use this command in this channel"
            )
            else -> ValidationResult.ok(this)
        }
    }

    abstract suspend fun execute(context: SlashCommandContext)

    open suspend fun onButton(context: ButtonContext): Boolean = false
    open suspend fun onModal(context: ModalContext): Boolean = false
    open suspend fun onReaction(context: ReactionContext): Boolean = false
}

data class SlashCommandContext(
    val event: GuildChatInputCommandInteractionCreateEvent,
)

data class ButtonContext(
    val event: ButtonInteractionCreateEvent,
)

data class ModalContext(
    val event: ModalSubmitInteractionCreateEvent,
)

data class ReactionContext(
    val event: ReactionAddEvent,
)

data class ValidationResult(
    val allowed: Boolean,
    val reason: String? = null,
    val module: CommandModule? = null,
) {
    companion object {
        fun ok(module: CommandModule) = ValidationResult(true, module = module)
        fun deny(reason: String) = ValidationResult(false, reason)
    }
}

/**
 * Tracks ongoing multistep flows. You can store one state object per message/user/etc.
 */
interface FlowStateStore<S : Any> {
    fun put(key: Snowflake, state: S)
    fun get(key: Snowflake): S?
    fun remove(key: Snowflake)
}
