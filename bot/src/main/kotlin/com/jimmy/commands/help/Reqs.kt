package com.jimmy.commands.help

import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.reqsInjection
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getRandomColor
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Reqs : BaseHelpCommand() {
    override val description: String = "Shows The Basic Requirements To Join Our Clans"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                embed {
                    title = "Minimum Requirements To Join"
                    description = reqsInjection(0)
                    color = getRandomColor()
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}