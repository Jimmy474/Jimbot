package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed

class THUpgradesCommand : BaseManagementCommand() {
    override val sub: SubCommandType = THUpgrades

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                JimbotStorage.data.thUpgradeFaqs.forEach { faq ->
                    embed {
                        description = faq
                    }
                }
            }
        }
    }
}