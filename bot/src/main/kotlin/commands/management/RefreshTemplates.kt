package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondEphemeral

@SlashCommand
class RefreshTemplates : BaseManagementCommand() {

    override val description: String = "Refreshes Message Templates Based On The TOML File."

    override suspend fun execute(context: SlashCommandContext) {
        JimbotStorage.loadAll()
        with(context.event) {
            interaction.respondEphemeral {
                content = "Templates Refreshed"
            }
        }
    }
}