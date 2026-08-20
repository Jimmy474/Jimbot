package com.jimmy.commands.management

import com.jimmy.ButtonIds
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.valueOfOrNull
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Message
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class TempCommand : BaseManagementCommand() {
    override val sub: SubCommandType = Temp

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                content = "test"
                embed {
                    title = "Temp Test"
                    description =
                        "This is a temp test. press buttons to run the temp function. <a:Verify:1380113460288946207>"
                    color = Color(0x00FF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                    timestamp = Clock.System.now()
                }
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.TempRun.name) {
                        emoji = DiscordPartialEmoji(name = "✅")
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.TempDelete.name) {
                        emoji = DiscordPartialEmoji(name = "❌")
                    }
                }
            }

        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            when (bId) {
                TempRun -> {
                    val respond = interaction.deferEphemeralResponse()
                    tempRunner(interaction.message)
                    respond.respond { content = "Temp Runner Finished" }
                }

                TempDelete -> {
                    val response = interaction.deferEphemeralResponse()
                    interaction.message.delete()
                    response.respond { content = "Temporary message deleted" }
                }
                else -> return false
            }
            return true
        }
    }

    suspend fun tempRunner(msg: Message) {
        msg.channel.createMessage("Temp Runner Started")
    }
}