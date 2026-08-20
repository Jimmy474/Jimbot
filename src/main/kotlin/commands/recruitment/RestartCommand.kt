package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class RestartCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = Restart

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val thread = interaction.channel.asChannelOfOrNull<TextChannelThread>()?.takeIf {
                it.parentId.value == channelsList["entry"] && it.appliedTags.contains(Snowflake(tagList["miss"]!!))
            } ?: run {
                response.respond {
                    embed {
                        title = "Not Allowed"
                        color = getRandomColor()
                        description =
                            "Restart Command Can Only Be Used In Forum Posts Where The Entry Process Is Paused"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            }

            val clashApi: ClashAPI by inject(ClashAPI::class.java)
            val (reqsMet, reqsEmbedDesc) = playerReqsCheck(clashApi.getPlayer(thread.name.split("|")[1].trim()))

            if (reqsMet) {
                thread.edit {
                    appliedTags = mutableListOf()
                }
            }

            response.respond {
                embed {
                    title =
                        "${JimbotStorage.emojiMap["modhex"]} **Requirements Check ${if (reqsMet) "Passed" else "Failed"}** ${JimbotStorage.emojiMap["modhex"]}"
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
        }
    }
}