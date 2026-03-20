package com.jimmy.commands.help

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.embed
import java.nio.file.Path
import kotlin.time.Clock

@SlashCommand
class Rules : BaseHelpCommand() {
    override val description: String = "Sends Server Rules"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                addFile(Path.of("./resources/images/rules.png"))
                embed {
                    title = "${JimbotStorage.SERVER_NAME_WITH_EMOJI} SERVER RULES"
                    color = Color(0x478500)
                    description = JimbotStorage.data.rules
                    image = "attachment://rules.png"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}