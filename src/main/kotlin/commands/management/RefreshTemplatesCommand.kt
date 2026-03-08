package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondEphemeral

class RefreshTemplatesCommand : BaseManagementCommand() {
    override val sub: SubCommandType = RefreshTemplates

    override suspend fun execute(context: SlashCommandContext) {
        JimbotStorage.loadConfig()
        with(context.event) {
            interaction.respondEphemeral {
                content = "Templates Refreshed"
            }
        }
    }
}