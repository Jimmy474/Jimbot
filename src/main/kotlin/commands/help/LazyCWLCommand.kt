package com.jimmy.commands.help

import com.jimmy.LAZY_CWL_MESSAGE
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class LazyCWLCommand : BaseHelpCommand() {
    override val sub: SubCommandType = LazyCwl

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                embed {
                    title = "${emojiMap["info"]} Lazy CWL Info"
                    color = Color(0x478500)
                    description = LAZY_CWL_MESSAGE
                    image =
                        "https://cdn.discordapp.com/attachments/1379787432500789288/1384226452999770143/cwlmedalschart.png?ex=6851a8d8&is=68505758&hm=17251c614f5c574b80302a8067464b5ba86b87683b268cf994767ae2d262b64a&"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}