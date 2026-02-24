package com.jimmy.commands.help

import com.jimmy.RULES_MESSAGE
import com.jimmy.SERVER_NAME_WITH_ANIME
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class RulesCommand : BaseHelpCommand() {
    override val sub: SubCommandType = Rules

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                embed {
                    title = "$SERVER_NAME_WITH_ANIME SERVER RULES"
                    color = Color(0x478500)
                    description = RULES_MESSAGE
                    image =
                        "https://cdn.discordapp.com/attachments/1379787432500789288/1384478185961291866/rules.png?ex=68529349&is=685141c9&hm=2327be9e0a69e63da0b3fd08e7114d11c1808aec90941fd2cc5122092b976d5b&"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}