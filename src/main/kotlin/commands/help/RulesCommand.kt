package com.jimmy.commands.help

import com.jimmy.RULES_MESSAGE
import com.jimmy.SERVER_NAME_WITH_ANIME
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.embed
import java.nio.file.Path
import kotlin.time.Clock

class RulesCommand : BaseHelpCommand() {
    override val sub: SubCommandType = Rules

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                addFile(Path.of("src/main/resources/rules.png"))
                embed {
                    title = "$SERVER_NAME_WITH_ANIME SERVER RULES"
                    color = Color(0x478500)
                    description = RULES_MESSAGE
                    image = "attachment://rules.png"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}