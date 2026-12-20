package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.GUILD_ID
import com.jimmy.classes.channelsList
import com.jimmy.classes.roleAliasMap
import com.jimmy.classes.tagList
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ServerLogService
import com.jimmy.database.ServerLogType.*
import com.jimmy.klash.api.KlashAPI
import com.jimmy.klash.api.KlashApiException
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
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.create.UserMessageCreateBuilder
import dev.kord.rest.builder.message.embed
import generated.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class Apply : BaseRecruitmentCommand() {

    override val description: String = "Shows The Steps To Apply For A Spot In Our Clans."

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                embed {
                    title = "Welcome To ${JimbotStorage.SERVER_NAME_WITH_EMOJI}"
                    description = JimbotStorage.data.applyInfo
                    color = getRandomColor()
                    timestamp = Clock.System.now()
                    authorFooter()
                }
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.Apply.NEW_ENTRY.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Apply.NEW_ENTRY.emoji)
                    }
                }
            }
        }
    }

    @ButtonHandler("apply","new_entry:🆕")
    suspend fun ButtonInteractionCreateEvent.onNewEntry() {
        interaction.modal(ModalIds.NewEntryPost.title, ModalIds.NewEntryPost.id) {
            label("Player Tag") {
                description = "Enter Your In Game Player Tag"
                textInput(TextInputStyle.Short, ModalIds.NewEntryPost.PLAYER_TAG) {
                    placeholder = "E.g. #1abcd2efg"
                    required = true
                }
            }
            label("Age & Country") {
                description = "Enter Your Age And Country Separated By Comma A \",\"."
                textInput(TextInputStyle.Short, ModalIds.NewEntryPost.AGE_COUNTRY) {
                    placeholder = "E.g. 21, United States"
                    required = true
                }
            }
            label("Screenshot 1") {
                description = "Upload A Screenshot Of Your In Game Profile Tab"
                fileUpload(ModalIds.NewEntryPost.SCREENSHOT_1) {
                    required = true
                }
            }
            label("Screenshot 2") {
                description = "Upload A Screenshot Of Your Active War Base Layout In Photo Mode"
                fileUpload(ModalIds.NewEntryPost.SCREENSHOT_2) {
                    required = true
                }
            }
            label("Screenshot 3") {
                description = "Upload A Screenshot Of Your Active War Base Selection Screen"
                fileUpload(ModalIds.NewEntryPost.SCREENSHOT_3) {
                    required = true
                }
            }
        }
    }

    @ModalHandler("new_entry_post", ["player_tag", "age_country", "screenshot_1", "screenshot_2", "screenshot_3"])
    suspend fun ModalContext.onNewEntryPost() {
        with(event) {
            var ts = Clock.System.now()
            val pTag = interaction.textInputs[ModalIds.NewEntryPost.PLAYER_TAG]!!.value!!.withPrefix("#")
            val ac = interaction.textInputs[ModalIds.NewEntryPost.AGE_COUNTRY]!!.value!!.split(",").map { it.trim() }
            val age = ac[0].toIntOrNull() ?: throw Exception("Age Not Found")
            val country = ac[1]

            val response = interaction.deferEphemeralResponse()
            try {
                val ss1Id = interaction.fileUploads[ModalIds.NewEntryPost.SCREENSHOT_1]?.valueIds[0]
                    ?: throw Exception("Screenshot 1 Not Found")
                val ss1 =
                    interaction.resolvedObjects?.attachments!![ss1Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 1 Is Either Not An Image Or Not Found"
                    )

                val ss2Id = interaction.fileUploads[ModalIds.NewEntryPost.SCREENSHOT_2]?.valueIds[0]
                    ?: throw Exception("Screenshot 2 Not Found")
                val ss2 =
                    interaction.resolvedObjects?.attachments!![ss2Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 2 Is Either Not An Image Or Not Found"
                    )

                val ss3Id = interaction.fileUploads[ModalIds.NewEntryPost.SCREENSHOT_3]?.valueIds[0]
                    ?: throw Exception("Screenshot 3 Not Found")
                val ss3 =
                    interaction.resolvedObjects?.attachments!![ss3Id].takeIf { it?.isImage == true } ?: throw Exception(
                        "Screenshot 3 Is Either Not An Image Or Not Found"
                    )

                val clashApi: KlashAPI by inject(KlashAPI::class.java)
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

                val [reqsMet, reqsEmbedDesc] = playerReqsCheck(player)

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
                        title = "${JimbotStorage.emojiMap["sloading"]} Varifying Information"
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
                        title =
                            "${JimbotStorage.emojiMap["check"]} **Process Started** ${JimbotStorage.emojiMap["check"]}"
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
                            "${JimbotStorage.emojiMap["modhex"]} **Requirements Check ${if (reqsMet) "Passed" else "Failed"}** ${JimbotStorage.emojiMap["modhex"]}"
                        color = Color(0x9B7EDE)
                        description = reqsEmbedDesc
                        timestamp = ts
                    } // Reqs Check

                    if (!reqsMet) {
                        embed {
                            title =
                                "${JimbotStorage.emojiMap["stop"]} **Process Paused** ${JimbotStorage.emojiMap["stop"]}"
                            color = Color(0XFDE74C)
                            description = "${member.mention} ${JimbotStorage.data.failedReq}"
                            timestamp = ts
                        } // Missing Reqs
                    }
                }
                msg.delete()
                response.respond { content = "Your Entry Post Has Been Submitted Successfully." }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
                log.error("Failed to process new entry post : ${e.stackTraceToString()}")
                interaction.respondEphemeral {
                    embed {
                        title = if (e is KlashApiException && e.statusCode == HttpStatusCode.NotFound) "Player With Tag : $pTag Not Found" else e.message
                        color = getRandomColor()
                        description = "An Error Has Occurred, Please Try Again."//injectEmoji(ENTRY_POST_DELETE_MESSAGE)
                        timestamp = Clock.System.now()
                    }
                }
            }
        }
    }

    suspend fun UserMessageCreateBuilder.logEmbeds(id: ULong) {
        val sls: ServerLogService by inject(ServerLogService::class.java)
        val allLogs = sls.getServerLogsByUserId(id).groupBy { it.type }
        val joinLogs = allLogs[JOIN] ?: emptyList()
        val exitLogs = allLogs[EXIT] ?: emptyList()
        val serverJoinLogs = allLogs[SERVER_JOIN] ?: emptyList()
        val serverExitLogs = allLogs[SERVER_EXIT] ?: emptyList()

        embed {
            title =
                "${JimbotStorage.emojiMap["serverjoin"]} **Server Join Logs** ${JimbotStorage.emojiMap["serverjoin"]}"
            color = Color(0xAAFF5E)
            field {
                name = "Time(s)"
                value = serverJoinLogs.map { it.timestamp }.joinToString("\n") { "<t:${it.epochSeconds}:F>" }
            }
        } // Server Join Log

        if (joinLogs.isNotEmpty()) {
            embed {
                title = "${JimbotStorage.emojiMap["join"]} **Join Logs** ${JimbotStorage.emojiMap["join"]}"
                color = Color(0xC2FF8C)
                joinLogs.forEachIndexed { i, (val authorizerId, val timestamp1 = timestamp, val notes) ->
                    field {
                        name = "${i + 1}. $notes"
                        value = "Authorized By : <@$authorizerId>\n" +
                                "Clan : $notes\n" +
                                "Time : <t:${timestamp1.epochSeconds}:F>\n"
                    }
                }
            } // Join Log
        }

        if (serverExitLogs.isNotEmpty()) {
            embed {
                title =
                    "${JimbotStorage.emojiMap["serverexit"]} **Server Exit Logs** ${JimbotStorage.emojiMap["serverexit"]}"
                color = Color(0xFF5353)
                field {
                    name = "Time(s)"
                    value = serverExitLogs.map { it.timestamp }.joinToString("\n") { "<t:${it.epochSeconds}:F>" }
                }
            } // Server Exit Log
        }

        if (exitLogs.isNotEmpty()) {
            embed {
                title = "${JimbotStorage.emojiMap["exit"]} **Exit Logs** ${JimbotStorage.emojiMap["exit"]}"
                color = Color(0xFF8A8A)
                exitLogs.forEachIndexed { i, (val authorizerId, val timestamp1 = timestamp, val notes) ->
                    field {
                        name = "${i + 1}."
                        value = "Authorized By : <@$authorizerId>\n" +
                                "Reason : $notes\n" +
                                "Time : <t:${timestamp1.epochSeconds}:F>\n"
                    }
                }
            } // Exit Log
        }
    }
}

