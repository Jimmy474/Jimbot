package com.jimmy.commands

import com.jimmy.annotations.CooldownType
import com.jimmy.classes.Argument
import com.jimmy.classes.CommandType
import com.jimmy.classes.JimLogger
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.DeferredEphemeralMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent
import generated.ButtonIds
import generated.ModalIds

abstract class CommandModule {

    val log = JimLogger.getLogger(this::class.java)
    val name: String get() = this::class.simpleName?.lowercase() ?: "unknown"

    abstract val root: CommandType

    open val category: String get() = root.name
    open val allowedRoles: Set<Snowflake> get() = emptySet()
    open val bannedRoles: Set<Snowflake> get() = emptySet()

    open val allowedChannels: Set<Snowflake> get() = emptySet()
    open val bannedChannels: Set<Snowflake> get() = emptySet()

    open val arguments: List<Argument> get() = emptyList()

    val command: String get() = "/${root.n} $name"
    val syntax: String get() = "$command " + arguments.joinToString(" ") { it.syntax }
    val key: String get() = "${root.n}:$name"

    abstract val description: String

    open val autoDefer: Boolean get() = false
    open val autoDeferEphemeral: Boolean get() = true
    open val cooldownSeconds: Long get() = 0L
    open val cooldownType: CooldownType get() = CooldownType.USER

    open suspend fun validate(context: SlashCommandContext): ValidationResult {
        return CommandPermissionEvaluator.evaluate(this, context)
    }

    abstract suspend fun execute(context: SlashCommandContext)

    open suspend fun onButton(context: ButtonContext): Boolean = false
    open suspend fun onModal(context: ModalContext): Boolean = false
    open suspend fun onReaction(context: ReactionContext): Boolean = false
}

data class SlashCommandContext(
    val event: GuildChatInputCommandInteractionCreateEvent,
    var deferredEphemeral: DeferredEphemeralMessageInteractionResponseBehavior? = null,
    var deferredPublic: DeferredPublicMessageInteractionResponseBehavior? = null,
)

data class ButtonContext(
    val event: ButtonInteractionCreateEvent,
    val buttonId: ButtonIds.ButtonId
)

data class ModalContext(
    val event: ModalSubmitInteractionCreateEvent,
    val id: String,
    val extraData: String?,
    val modalId: ModalIds? = null,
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

interface FlowStateStore<S : Any> {
    fun put(key: Snowflake, state: S)
    fun get(key: Snowflake): S?
    fun remove(key: Snowflake)
}
