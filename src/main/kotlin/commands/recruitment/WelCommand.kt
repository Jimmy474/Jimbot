package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
import com.lycoon.clashapi.core.exceptions.NotFoundException
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.ForumChannel
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class WelCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = Wel

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val col = getRandomColor()
            val desc = injectEmoji(WELCOME_MESSAGE)
            interaction.respondPublic {
                embed {
                    title = "Welcome To $SERVER_NAME_WITH_EMOJI"
                    description = desc
                    color = col
                    timestamp = Clock.System.now()
                    authorFooter()
                }
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.NewEntry.name) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.NewEntry.emoji)
                    }
                }
            }
        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        if (Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) != NewEntry) return false
        context.event.interaction.modal(ModalIds.NEW_ENTRY_POST.name, ModalIds.NEW_ENTRY_POST.n) {
            label("Player Tag") {
                description = "Enter Your In Game Player Tag"
                textInput(TextInputStyle.Short, ModalIds.NEW_ENTRY_POST.tInputIds[0]) {
                    placeholder = "E.g. #1abcd2efg"
                    required = true
                }
            }
            label("Age & Country") {
                description = "Enter Your Age And Country Separated By Comma A \",\"."
                textInput(TextInputStyle.Short, ModalIds.NEW_ENTRY_POST.tInputIds[1]) {
                    placeholder = "E.g. 21, United States"
                    required = true
                }
            }
            label("Screenshot 1") {
                description = "Upload A Screenshot Of Your In Game Profile Tab"
                fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[2]) {
                    required = true
                }
            }
            label("Screenshot 2") {
                description = "Upload A Screenshot Of Your Active War Base Layout In Photo Mode"
                fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[3]) {
                    required = true
                }
            }
            label("Screenshot 3") {
                description = "Upload A Screenshot Of Your Active War Base Selection Screen"
                fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[4]) {
                    required = true
                }
            }
        }
        return true
    }

    @Suppress("D")
    override suspend fun onModal(context: ModalContext): Boolean {
        if (context.event.interaction.modalId != ModalIds.NEW_ENTRY_POST.name) return false
        with(context.event) {
            var ts = Clock.System.now()
            val pTag = interaction.textInputs[ModalIds.NEW_ENTRY_POST.tInputIds[0]]!!.value!!.withPrefix("#")
            val ac = interaction.textInputs[ModalIds.NEW_ENTRY_POST.tInputIds[1]]!!.value!!.split(",").map { it.trim() }
            val age = ac[0].toIntOrNull() ?: throw Exception("Age Not Found")
            val country = ac[1]

            val response = interaction.deferEphemeralResponse()
            try {
                val ss1Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[2]]?.valueIds[0]
                    ?: throw Exception("Screenshot 1 Not Found")
                val ss1 =
                    interaction.resolvedObjects?.attachments!![ss1Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 1 Is Either Not An Image Or Not Found"
                    )

                val ss2Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[3]]?.valueIds[0]
                    ?: throw Exception("Screenshot 2 Not Found")
                val ss2 =
                    interaction.resolvedObjects?.attachments!![ss2Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 2 Is Either Not An Image Or Not Found"
                    )

                val ss3Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[4]]?.valueIds[0]
                    ?: throw Exception("Screenshot 3 Not Found")
                val ss3 =
                    interaction.resolvedObjects?.attachments!![ss3Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 3 Is Either Not An Image Or Not Found"
                    )

                val clashApi: ClashAPI by inject(ClashAPI::class.java)
                val jimbot: Kord by inject(Kord::class.java)
                val player = clashApi.getPlayer(pTag)
                val entryChannel =
                    jimbot.getGuild(GUILD_ID).getChannelOfOrNull<ForumChannel>(Snowflake(channelsList["entry"]!!))
                        ?: throw Exception("Entry Channel Not Found")

//        val response: String
//        HttpClient(CIO).use {
//            response = it.get(getChocolateLink(player.tag)).bodyAsText()
//        }
//        val ccr = parseChocolatePage(player.clan?.name,response)

                val (reqsMet, reqsEmbedDesc) = playerReqsCheck(player)

                val member = interaction.user.asMember(GUILD_ID)
                val isNew = member.roleIds.contains(Snowflake(roleAliasMap["member"]!!.id))
                val newOrRe = if (isNew) "new" else "reApp"
                val channel = entryChannel.startPublicThread("${member.username} | ${player.tag} | ${player.name}") {
                    reason = "New Entry Post For ${member.mention}"
                    applyTag(Snowflake(tagList[newOrRe]!!))
                    if (!reqsMet) applyTag(Snowflake(tagList["miss"]!!))
//            if(ccr.banList.isNotEmpty()) applyTag(Snowflake(tagList["banHis"]!!))
//            if(ccr.susListClans.isNotEmpty()) applyTag(Snowflake(tagList["susHis"]!!))
                    message {
                        content = member.mention
                        embed {
                            title = "${if (isNew) "New Entry" else "Re Apply"} Post"
                            field { value = "**Tag :** ${getPlayerTagWithLink(player)}" }
                            field { value = "**Age :** $age" }
                            field { value = "**Country :** $country" }
                        }
                        embed {
                            title = "Screenshot Of In Game Profile Tab"
                            image = ss1.url
                        }
                        embed {
                            title = "Screenshot Of War Base Screen"
                            image = ss2.url
                        }
                        embed {
                            title = "Screenshot Of War Base Selection Screen"
                            image = ss3.url
                        }
                    }
                }
                val msg = channel.createMessage {
                    embed {
                        title = "${emojiMap["sloading"]} Varifying Information"
                        color = Color(0x123123)
                        description = "Your Information Is Being Varified, Please Be Patient."
                        field {
                            value =
                                "-# This Message Will Be Automatically Deleted In Response To The Varification Results Arrival."
                        }
                        timestamp = ts
                    }
                }

                ts = Clock.System.now()
                channel.createMessage {
                    content = roleAliasMap["gate"]!!.mention
                    embed {
                        title = "${emojiMap["check"]} **Process Started** ${emojiMap["check"]}"
                        color = Color(0x20A4F3)
                        description = "* ${member.mention} Your Entry Process Has Started.\n" +
                                "> * ${roleAliasMap["gate"]!!.mention} Will Verify The Following Information And Contact You.\n" +
                                "> * Please Wait Patiently In The Meantime.\n" +
                                "> * If You Have Any Questions Ask Here."
                        timestamp = ts
                    } // Process Started

                    logEmbeds(member.id.value)
                    playerEmbeds(player, ChocolateClashResult(), ts)

                    embed {
                        title =
                            "${emojiMap["modhex"]} **Requirements Check ${if (reqsMet) "Passed" else "Failed"}** ${emojiMap["modhex"]}"
                        color = Color(0x9B7EDE)
                        description = reqsEmbedDesc
                        timestamp = ts
                    } // Reqs Check

                    if (!reqsMet) {
                        embed {
                            title = "${emojiMap["stop"]} **Process Paused** ${emojiMap["stop"]}"
                            color = Color(0XFDE74C)
                            description = "${member.mention} $FAILED_REQ_MESSAGE"
                            timestamp = ts
                        } // Missing Reqs
                    }
                }
                msg.delete()
                response.respond { content = "Your Entry Post Has Been Submitted Successfully." }
            } catch (e: Exception) {
                log.error("Failed to process new entry post : ${e.stackTraceToString()}")
                interaction.respondEphemeral {
                    embed {
                        title = if (e is NotFoundException) "Player With Tag : $pTag Not Found" else e.message
                        color = getRandomColor()
                        description = "An Error Has Occurred, Please Try Again."//injectEmoji(ENTRY_POST_DELETE_MESSAGE)
                        timestamp = Clock.System.now()
                    }
                }
            }
        }
        return true
    }
}

