package com.jimmy.commands.recruitment

import com.jimmy.ButtonIds
import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.SpotsInfo
import com.jimmy.classes.channelsList
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.valueOfOrNull
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.GuildBehavior
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.getChannelOf
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Clock

@SlashCommand
class SpotsInitiate : BaseRecruitmentCommand() {
    override val description: String = "Creates Messages In Spots Info Channel For Recruitment Tracking."

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val guild = interaction.guild
            loadSpotsInfo(guild)
        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            when (bId) {
                SpotsUp -> manageSpots()
                SpotsDown -> manageSpots(false)
                else -> return false
            }
            return true
        }
    }

    suspend fun ButtonInteractionCreateEvent.manageSpots(add: Boolean = true) {

        val response = interaction.deferEphemeralResponse()

        val clanRoles = JimbotStorage.clansList.map { it.mainRole }

        val msg = interaction.message
        val th = msg.embeds[0].title?.replaceBefore("TH", "")?.removePrefix("TH")?.trim()?.toIntOrNull()
        val role = interaction.user.asMember(msg.getGuild().id).roleIds.firstOrNull { it.value in clanRoles }

        if (role == null) {
            response.respond {
                content = "You Are Not In Any Clan. How Did You Even Became A Co-Leader or Leader ???"
            }
            return
        }

        val spot = JimbotStorage.spots.find { it.th == th }
        spot?.let {
            if (add) it.queue.addLast(role)
            else it.queue.remove(role)
            msg.edit {
                embeds?.removeAt(0)
                embed {
                    queueEmbed(it)
                }
            }
        }

        response.respond {
            embed {
                description = """
                    1 Instance Of <@&${role.value}> ${if (add) "Added To" else "Removed  From"} TH$th Queue.
                    ${if (add) "> * Check For Already Waiting Players in the <#${channelsList["entry"]}> Forum By Filtering Using TH$th Tag." else ""}
                """.trimIndent()
            }
        }
    }
}

fun EmbedBuilder.queueEmbed(info: SpotsInfo) {
    title = "${JimbotStorage.emojiMap["th${info.th}"]} TH${info.th}"
    color = info.color
    field {
        name = "Queue"
        value = info.queue.mapIndexed { i, it -> "$i. <@&${it.value}>" }.joinToString("\n")
    }
    timestamp = Clock.System.now()
}

suspend fun loadSpotsInfo(guild: GuildBehavior) {
    val channel = guild.getChannelOf<TextChannel>(Snowflake(channelsList["spots"]!!))
    channel.messages.collectLatest { msg ->
        if (msg.embeds.isNotEmpty()) {
            val th = msg.embeds[0].title?.replaceBefore("TH", "")?.removePrefix("TH")?.trim()?.toIntOrNull()
            th?.let { th ->
                JimbotStorage.spots.find { it.th == th }?.let { info ->
                    info.msgId = msg.id
                    val queue =
                        msg.embeds[0].fields[0].value.split("\n").filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }
                            ?.map {
                                Snowflake(
                                    it.replaceBefore("<", "").removePrefix("<@&").removeSuffix(">").trim().toULong()
                                )
                            }
                    if (queue != null) info.queue.addAll(queue)
                    info.init = true
                }
            }
        }
    }
    if (JimbotStorage.spots.any { !it.init }) {
        JimbotStorage.spots.forEach { info ->
            info.msgId?.let { channel.deleteMessage(it) }
            val newMsg = channel.createMessage {
                embed {
                    queueEmbed(info)
                }
                actionRow {
                    interactionButton(ButtonStyle.Success, ButtonIds.SpotsUp.name) {
                        emoji = DiscordPartialEmoji(name = "🔼")
                    }
                    interactionButton(ButtonStyle.Danger, ButtonIds.SpotsDown.name) {
                        emoji = DiscordPartialEmoji(name = "🔽")
                    }
                }
            }
            info.msgId = newMsg.id
            info.init = true
        }
    }
}