package com.jimmy.commands

import com.jimmy.JimbotStorage
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent

object CommandValidator {

    private val hexColorRegex = Regex("^#[0-9a-fA-F]{6}$")

    fun validateArguments(
        command: CommandModule,
        event: GuildChatInputCommandInteractionCreateEvent
    ): ValidationResult {
        val subCommand = event.interaction.command as? SubCommand
        val options = subCommand?.options ?: event.interaction.command.options

        for (arg in command.arguments) {
            val optionValue = options[arg.name]
            if (!arg.optional && optionValue == null) {
                return ValidationResult.deny("Missing required argument: ${arg.name}")
            }

            if (optionValue != null) {
                val validationErr = validateType(arg, event)
                if (validationErr != null) {
                    return ValidationResult.deny(validationErr)
                }
            }
        }

        return ValidationResult.ok(command)
    }

    private fun validateType(
        arg: Argument,
        event: GuildChatInputCommandInteractionCreateEvent
    ): String? {
        val strings = event.interaction.command.strings
        val integers = event.interaction.command.integers

        return when (arg.type) {
            ArgumentType.Color -> {
                val colorStr = strings[arg.name]
                if (colorStr != null && !hexColorRegex.matches(colorStr)) {
                    "Invalid hex color format for '${arg.name}'. Expected format: #RRGGBB (e.g. #478500)"
                } else null
            }

            ArgumentType.PlayerTag, ArgumentType.ClanTag -> {
                val tagStr = strings[arg.name]
                if (tagStr != null && !tagStr.startsWith("#")) {
                    "Invalid tag format for '${arg.name}'. Tag must start with '#'"
                } else null
            }

            ArgumentType.TownHall -> {
                val th = integers[arg.name]
                if (th != null && th.toInt() !in JimbotStorage.thRange) {
                    "Invalid Town Hall level for '${arg.name}'. Must be between ${JimbotStorage.thRange.first} and ${JimbotStorage.thRange.last}"
                } else null
            }

            ArgumentType.TownHallFullRange -> {
                val th = integers[arg.name]
                if (th != null && th.toInt() !in JimbotStorage.thRangeFull) {
                    "Invalid Town Hall level for '${arg.name}'. Must be between ${JimbotStorage.thRangeFull.first} and ${JimbotStorage.thRangeFull.last}"
                } else null
            }

            ArgumentType.Count -> {
                val count = integers[arg.name]
                if (count != null && count !in 1L..5L) {
                    "Invalid count for '${arg.name}'. Must be between 1 and 5"
                } else null
            }

            ArgumentType.Timestamp -> {
                val ts = integers[arg.name]
                if (ts != null && ts < 0) {
                    "Invalid timestamp for '${arg.name}'. Must be a positive epoch number"
                } else null
            }

            else -> null
        }
    }
}
