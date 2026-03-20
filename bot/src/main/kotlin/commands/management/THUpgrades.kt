package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed

@SlashCommand
class THUpgrades : BaseManagementCommand() {

    override val description: String = "Sends A List Of Priority Upgrades For All Townhalls"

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