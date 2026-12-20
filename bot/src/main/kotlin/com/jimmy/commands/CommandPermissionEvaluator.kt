package com.jimmy.commands

import com.jimmy.JimbotStorage
import com.jimmy.classes.roleAliasMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.interaction.SubCommand
import generated.GeneratedCommands

object CommandPermissionEvaluator {

    suspend fun evaluate(command: CommandModule, context: SlashCommandContext): ValidationResult {
        val user = context.event.interaction.user
        val roles = user.roleIds
        val channelId = context.event.interaction.channelId
        val sub = (context.event.interaction.command as? SubCommand)?.name?.lowercase() ?: command.name
        val key = "${command.root.n}:$sub"
        val descriptor = GeneratedCommands.descriptorsByKey[key]

        if (user.isBot) {
            return ValidationResult.deny("Bots cannot use this command")
        }

        if (!JimbotStorage.env.isProduction) {
            val tLeadRole = roleAliasMap["tLead"]?.sf
            val isTechLead = tLeadRole != null && roles.contains(tLeadRole)
            val isGuildOwner = user.isOwner()
            if (!isTechLead && !isGuildOwner) {
                return ValidationResult.deny("You are not a Tech Lead, Only Tech Leads Can Run Commands Of The Dev Bot.")
            }
        }

        if (user.isOwner()) {
            return ValidationResult.ok(command)
        }

        val requiredRoleAliases = descriptor?.requiredRoles ?: emptyList()
        val requiredRoleSnowflakes = requiredRoleAliases.mapNotNull { roleAliasMap[it]?.sf }.toSet()
        val allAllowedRoles = command.allowedRoles + requiredRoleSnowflakes

        if (allAllowedRoles.isNotEmpty() && roles.intersect(allAllowedRoles).isEmpty()) {
            return ValidationResult.deny("You are not allowed to use this command")
        }

        if (command.bannedRoles.isNotEmpty() && roles.intersect(command.bannedRoles).isNotEmpty()) {
            return ValidationResult.deny("You are not allowed to use this command")
        }

        val requiredChannelStrings = descriptor?.requiredChannels ?: emptyList()
        val requiredChannelSnowflakes = requiredChannelStrings.mapNotNull { it.toLongOrNull()?.let { id -> Snowflake(id) } }.toSet()
        val allAllowedChannels = command.allowedChannels + requiredChannelSnowflakes

        if (allAllowedChannels.isNotEmpty() && channelId !in allAllowedChannels) {
            return ValidationResult.deny("You are not allowed to use this command in this channel")
        }

        if (command.bannedChannels.isNotEmpty() && channelId in command.bannedChannels) {
            return ValidationResult.deny("You are not allowed to use this command in this channel")
        }

        return ValidationResult.ok(command)
    }
}
