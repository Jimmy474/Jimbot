package com.jimmy.commands.help

import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.CommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic

@SlashCommand
class ListAllCommands : BaseHelpCommand() {
    override val description: String = "Lists All Commands And Sub Commands"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                CommandType.entries.forEach { cmd ->
                    groupCommandsListEmbed(cmd)
                }
            }
        }
    }
}