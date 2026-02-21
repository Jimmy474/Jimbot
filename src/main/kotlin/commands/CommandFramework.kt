package com.jimmy.commands

import dev.kord.common.entity.Snowflake
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent

/**
 * Single place model for one slash command + all follow-up interactions.
 */
interface CommandModule {
    val root: String
    val sub: String

    suspend fun validate(context: SlashCommandContext): ValidationResult = ValidationResult.ok()
    suspend fun execute(context: SlashCommandContext)

    suspend fun onButton(context: ButtonContext): Boolean = false
    suspend fun onModal(context: ModalContext): Boolean = false
    suspend fun onReaction(context: ReactionContext): Boolean = false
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
) {
    companion object {
        fun ok() = ValidationResult(true)
        fun deny(reason: String) = ValidationResult(false, reason)
    }
}

/**
 * Tracks ongoing multi-step flows. You can store one state object per message/user/etc.
 */
interface FlowStateStore<S : Any> {
    fun put(key: Snowflake, state: S)
    fun get(key: Snowflake): S?
    fun remove(key: Snowflake)
}
