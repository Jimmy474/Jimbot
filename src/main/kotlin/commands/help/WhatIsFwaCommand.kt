package com.jimmy.commands.help

import com.jimmy.SubCommandType
import com.jimmy.WHAT_IS_FWA_MESSAGE
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class WhatIsFwaCommand : BaseHelpCommand() {
    override val sub: SubCommandType = WhatIsFwa

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                embed {
                    title = "${emojiMap["info"]} What Is FWA"
                    color = Color(0x478500)
                    thumbnail {
                        url =
                            "https://cdn.discordapp.com/attachments/1379787432500789288/1384231238306369578/fwa.png?ex=6851ad4c&is=68505bcc&hm=0cfbb0024a60c3e4571165881d22372a9c93099492b42154c1be7289865b5393&"
                    }
                    description = WHAT_IS_FWA_MESSAGE
                    image =
                        "https://cdn.discordapp.com/attachments/1379787432500789288/1384231238096912414/fwapoints.jpg?ex=6851ad4c&is=68505bcc&hm=fc94cfa10e11f0f33b206150c1700a81fe49739b6bfb5eaf289ba1408f2ccdc1&"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}