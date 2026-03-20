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
class WhatIsFwa : BaseHelpCommand() {
    override val description: String = "Sends FWA Info"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                addFile(Path.of("./resources/images/fwa.png"))
                addFile(Path.of("./resources/images/fwapoints.jpg"))
                embed {
                    title = "${JimbotStorage.emojiMap["info"]} What Is FWA"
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