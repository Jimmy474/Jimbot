package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.response.respond

@SlashCommand
class RefreshTemplates : BaseManagementCommand() {

    override val description: String = "Refreshes Message Templates Based On The TOML File."

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.event.interaction.deferEphemeralResponse()
        JimbotStorage.loadAll()
        response.respond {
            content = "Templates Refreshed"
        }
    }
}