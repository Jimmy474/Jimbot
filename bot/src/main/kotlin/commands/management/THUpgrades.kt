package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.rest.builder.message.embed

@SlashCommand
class THUpgrades : BaseManagementCommand() {

    override val description: String = "Sends A List Of Priority Upgrades For All Townhalls"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val chunks = JimbotStorage.data.thUpgradeFaqs.chunked(10)
            val response = interaction.respondEphemeral {
                chunks.first().forEach {
                    embed {
                        description = it
                    }
                }
            }

            chunks.drop(1).forEach { faqs ->
                response.createPublicFollowup {
                    faqs.forEach {
                        embed {
                            description = it
                        }
                    }
                }
            }

        }
    }
}