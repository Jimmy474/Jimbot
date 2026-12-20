package com.jimmy.commands.sync

import com.jimmy.JimbotStorage
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getMessageLink
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.getChannelOf
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import generated.ButtonIds
import kotlin.time.Clock

@SlashCommand
class SyncPost : BaseSyncCommand() {
    override val description: String =
        "Send The Sync Message To Sync Channel. Responses Will Be Sent To Clan Specific Rep Talk Channel   ."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Timestamp, false))
    override val allowedRoles: Set<Snowflake> = roleSet("repLns")

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val tm = interaction.command.integers[ArgumentType.Timestamp.n]

            val syncDetails = interaction.guild.getChannelOf<TextChannel>(SyncHelper.details)

            val syncMessage = syncDetails.createMessage {
                content = JimbotStorage.clansList.joinToString(" ") { it.repsMention }
                embed {
                    title = "${JimbotStorage.emojiMap["ticking"]} Next Sync ${JimbotStorage.emojiMap["ticking"]}"
                    color = Color(0x00FF00)
                    field {
                        name = "__**On**__"
                        value = "<t:$tm:F>"
                    }
                    field {
                        name = "__**Countdown**__"
                        value = "<t:$tm:R>"
                    }
                    field {
                        name = "__**Participation**__"
                        value = "* Your Response Will Be Updated In Your Clan Specific Rep Talk Channel.\n" +
                                "* Responding Again Will Overwrite Your Previous Response.\n" +
                                "* Click A Button Below To Indicate Your Status For The Next War Sync.\n" +
                                "> * ✅ : You __**Will Be**__ Present At Sync Time And Start The Sync.\n" +
                                "> * ❌ : You __**Will Not Be**__ Present At Sync Time.\n" +
                                "> * ⚠️ : You __**Might Be**__ Present At Sync Time But Chances Are Low.\n" +
                                "> * ❔ : You __**Can Be**__ Present At Sync Time And Start The Sync If Needed To Otherwise Not.\n"
                    }
                    timestamp = Clock.System.now()
                    authorFooter()
                }
                actionRow {
                    interactionButton(ButtonStyle.Secondary, ButtonIds.Sync.YES.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Sync.YES.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.Sync.NO.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Sync.NO.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.Sync.MIGHT.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Sync.MIGHT.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.Sync.CAN.id) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.Sync.CAN.emoji)
                    }
                }
            }

            JimbotStorage.syncMessageResponses[syncMessage.id] = JimbotStorage.clansList.map {
                interaction.guild.getChannelOf<TextChannel>(Snowflake(it.trackedIds.repTalkChannel)).createEmbed {
                    title =
                        "${JimbotStorage.emojiMap["ticking"]} ${it.name} Sync Participation ${JimbotStorage.emojiMap["ticking"]}"
                    description = "This Is Sync Participation Of ${it.repsMention} For Sync Post ${
                        getMessageLink(interaction.guildId.value, syncMessage)
                    }"
                    color = Color(0x00FF00)
                    field { name = ButtonIds.Sync.YES.titleEmoji }
                    field { name = ButtonIds.Sync.NO.titleEmoji }
                    field { name = ButtonIds.Sync.MIGHT.titleEmoji }
                    field { name = ButtonIds.Sync.CAN.titleEmoji }
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }.map { SyncInfo(it) }.toSet()

            response.respond {
                embed {
                    title =
                        "${JimbotStorage.emojiMap["ticking"]} Next Sync Post Created Successfully ${JimbotStorage.emojiMap["ticking"]}"
                    timestamp = Clock.System.now()
                    color = Color(0x00FF00)
                    authorFooter()
                }
            }
            log.info("New Sync Message Created With ID: ${syncMessage.id}")
        }
    }

    @ButtonHandler("sync","yes:✅")
    suspend fun ButtonInteractionCreateEvent.onYes() = updateSyncResponse(ButtonIds.Sync.YES)
    @ButtonHandler("sync","no:❌")
    suspend fun ButtonInteractionCreateEvent.onNo() = updateSyncResponse(ButtonIds.Sync.NO)
    @ButtonHandler("sync","might:⚠️")
    suspend fun ButtonInteractionCreateEvent.onMight() = updateSyncResponse(ButtonIds.Sync.MIGHT)
    @ButtonHandler("sync","can:❔")
    suspend fun ButtonInteractionCreateEvent.onCan() = updateSyncResponse(ButtonIds.Sync.CAN)
}

suspend fun ButtonInteractionCreateEvent.updateSyncResponse(id: ButtonIds.ButtonId) {

    val ack = interaction.deferEphemeralResponse()

    val guild = interaction.message.getGuild()
    val mem = interaction.user.asMember(guild.id)

    val syncDetailsMsg = JimbotStorage.syncMessageResponses[interaction.message.id]
    syncDetailsMsg?.let { infoSet ->
        val repChannel = mem.roleIds.firstOrNull { it in SyncHelper.rolesToChannel.keys }
            ?.let { id -> SyncHelper.rolesToChannel[id]?.let { guild.getChannelOfOrNull<TextChannel>(it) } }
        val syncInfo = infoSet.firstOrNull { it.msg.channel.asChannelOf<TextChannel>() == repChannel }
        syncInfo?.let { (val msg, val responses) ->
            responses.firstNotNullOfOrNull { if (it.value.contains(mem.id)) it.value else null }?.remove(mem.id)
            responses[id]?.add(mem.id)
            msg.edit {
                val oldEmb = msg.embeds[0]
                embeds?.clear()
                embed {
                    title = oldEmb.title
                    description = oldEmb.description
                    color = oldEmb.color
                    timestamp = oldEmb.timestamp
                    responses.toList().sortedBy { it.first.id }.forEach { (val first, val second) ->
                        field {
                            name = first.titleEmoji
                            value = second.joinToString { "<@${it.value}>\n" }
                        }
                    }
                    footer {
                        icon = oldEmb.footer?.iconUrl
                        text = oldEmb.footer?.text ?: ""
                    }
                }
            }
            ack.respond { content = "Sync Response Updated." }
            return
        }
        ack.respond { content = "Sync Info Message In Rep Specific Channel Not Found." }
        return
    }

    ack.respond { content = "Sync Details Message Not Found" }
}