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

class WhatIsFwaCommand : BaseHelpCommand() {
    override val sub: SubCommandType = WhatIsFwa

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                addFile(Path.of("src/main/resources/fwa.png"))
                addFile(Path.of("src/main/resources/fwapoints.jpg"))
                embed {
                    title = "${emojiMap["info"]} What Is FWA"
                    color = Color(0x478500)
                    thumbnail { url = "attachment://fwa.png" }
                    description = JimbotStorage.data.whatIsFwa
                    image = "attachment://fwapoints.jpg"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}