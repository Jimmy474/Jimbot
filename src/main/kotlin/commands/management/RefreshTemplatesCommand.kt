package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.response.respond

class RefreshTemplatesCommand : BaseManagementCommand() {
    override val sub: SubCommandType = RefreshTemplates

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.event.interaction.deferEphemeralResponse()
        JimbotStorage.loadAll()
        response.respond {
            content = "Templates Refreshed"
        }
    }
}