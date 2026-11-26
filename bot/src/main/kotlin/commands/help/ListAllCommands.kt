package com.jimmy.commands.help

import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.commands.CommandModule
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import generated.GeneratedCommands
import kotlin.time.Clock

@SlashCommand
class ListAllCommands : BaseHelpCommand() {
    override val description: String = "Lists All Commands And Sub Commands"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val chunks = GeneratedCommands.byCategory.toList().chunked(10)
            val resp = interaction.respondPublic {
                chunks.first().forEach { [category, commands] ->
                    embed {
                        buildEmbed(category, commands)
                    }
                }
            }

            chunks.drop(1).forEach {
                resp.createPublicFollowup {
                    it.forEach {[category, commands] ->
                        embed {
                            buildEmbed(category, commands)
                        }
                    }
                }
            }
        }
    }

    context(evt: GuildChatInputCommandInteractionCreateEvent)
    private fun EmbedBuilder.buildEmbed(
        category: String,
        commands: List<CommandModule>
    ) {
        title = "📘 Jimbot $category Commands"
        description = "Commands For $category Related Tasks"
        color = Color(0x478500)
        commands.forEach { cmd ->
            field {
                name = "`${cmd.command}`"
                value = cmd.description
            }
        }
        timestamp = Clock.System.now()
        authorFooter()
    }
}
