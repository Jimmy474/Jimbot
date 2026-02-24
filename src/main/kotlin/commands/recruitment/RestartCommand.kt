package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class RestartCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = Restart

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.channel.asChannelOfOrNull<TextChannelThread>()?.let {
                it.parentId.value == channelsList["entry"] && it.appliedTags.contains(Snowflake(tagList["miss"]!!))
            }?.let {
                val channel = interaction.channel.asChannelOf<TextChannelThread>()
                val tag = channel.name.split("|")[1].trim()
                val clashApi: ClashAPI by inject(ClashAPI::class.java)

                val player = clashApi.getPlayer(tag)
                val (reqsMet, reqsEmbedDesc) = playerReqsCheck(player)

                if (reqsMet) {
                    channel.edit {
                        appliedTags?.remove(Snowflake(tagList["miss"]!!))
                    }
                }

                interaction.respondPublic {
                    embed {
                        title =
                            "${emojiMap["modhex"]} **Requirements Check ${if (reqsMet) "Passed" else "Failed"}** ${emojiMap["modhex"]}"
                        color = Color(0x9B7EDE)
                        description = reqsEmbedDesc
                        if (!reqsMet) {
                            field {
                                inline = true
                                name = "__**Still Missing**__"
                                value = "Please Fulfil The requirements Before Re Starting The Process."
                            }
                        }
                        timestamp = Clock.System.now()
                        authorFooter()
                    } // Reqs Check
                }
            } ?: run {
                interaction.respondPublic {
                    embed {
                        title = "Not Allowed"
                        color = getRandomColor()
                        description =
                            "Restart Command Can Only Be Used In Forum Posts Where The Entry Process Is Paused"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }
}