package com.jimmy.commands.help

import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.embed
import java.nio.file.Path
import kotlin.time.Clock

class LazyCWLCommand : BaseHelpCommand() {
    override val sub: SubCommandType = LazyCwl

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                addFile(Path.of("./resources/images/cwlmedalschart.png"))
                embed {
                    title = "${emojiMap["info"]} Lazy CWL Info"
                    color = Color(0x478500)
                    description = JimbotStorage.data.lazyCwl
                    image = "attachment://cwlmedalschart.png"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}