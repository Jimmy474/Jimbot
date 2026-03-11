package com.jimmy.commands.help

import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.classes.reqsInjection
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getRandomColor
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class ReqsCommand : BaseHelpCommand() {
    override val sub: SubCommandType = Reqs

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