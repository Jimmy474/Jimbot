package com.jimmy.commands.help

import com.jimmy.CommandType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic

class ListAllCommandsCommand : BaseHelpCommand() {
    override val sub: SubCommandType = ListAllCommands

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