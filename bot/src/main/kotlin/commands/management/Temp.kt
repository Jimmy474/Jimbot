package com.jimmy.commands.management

import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Message
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Temp : BaseManagementCommand() {

    companion object {
        const val TEMP_RUN = "TempRun"
        const val TEMP_DELETE = "TempDelete"
    }

    override val description: String = "Temporary Command For Development Purposes."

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
                    interactionButton(ButtonStyle.Primary, TEMP_RUN) {
                        emoji = DiscordPartialEmoji(name = "✅")
                    }
                    interactionButton(ButtonStyle.Secondary, TEMP_DELETE) {
                        emoji = DiscordPartialEmoji(name = "❌")
                    }
                }
            }

        }
    }

    @ButtonHandler(TEMP_RUN)
    private suspend fun ButtonInteractionCreateEvent.tempRunButtonHandler() {
        val respond = interaction.deferEphemeralResponse()
        tempRunner(interaction.message)
        respond.respond { content = "Temp Runner Finished" }
    }

    @ButtonHandler(TEMP_DELETE)
    private suspend fun ButtonInteractionCreateEvent.tempDeleteButtonHandler() {
        interaction.message.delete()
    }

    suspend fun tempRunner(msg: Message) {
        msg.channel.createMessage("Temp Runner Started")
    }
}