package com.jimmy.commands.management

import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Message
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import generated.ButtonIds
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class Temp : BaseManagementCommand() {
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
                    interactionButton(ButtonStyle.Primary, ButtonIds.Temp.RUN.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Temp.RUN.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.Temp.DELETE.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Temp.DELETE.emoji)
                    }
                }
            }

        }
    }

    @ButtonHandler("temp","run:✅")
    suspend fun ButtonInteractionCreateEvent.tempRunButtonHandler() {
        val respond = interaction.deferEphemeralResponse()
        tempRunner(interaction.message)
        respond.respond { content = "Temp Runner Finished" }
    }

    @ButtonHandler("temp","delete:❌")
    suspend fun ButtonInteractionCreateEvent.tempDeleteButtonHandler() {
        interaction.message.delete()
    }

    suspend fun tempRunner(msg: Message) {
        val ps by inject<PlayerService>(PlayerService::class.java)
        val _ = ps.exitClan("#229LVQVR")
    }
}