package com.jimmy.commands.sync

import com.jimmy.*
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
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
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class SyncPost : BaseSyncCommand() {
    override val description: String =
        "Send The Sync Message To Sync Channel. Responses Will Be Sent To Clan Specific Rep Talk Channel   ."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Timestamp, false))
    override val allowedRoles: Set<Snowflake> = roleSet("repLns")

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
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
                    interactionButton(ButtonStyle.Secondary, ButtonIds.SyncYes.name) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.SyncYes.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.SyncNo.name) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.SyncNo.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.SyncMight.name) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.SyncMight.emoji)
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.SyncCan.name) {
                        emoji = DiscordPartialEmoji(name = ButtonIds.SyncCan.emoji)
                    }
                }
            }

            JimbotStorage.syncMessageResponses[syncMessage.id] = JimbotStorage.clansList.map {
                interaction.guild.getChannelOf<TextChannel>(Snowflake(it.repTalkChannel)).createEmbed {
                    title =
                        "${JimbotStorage.emojiMap["ticking"]} ${it.name} Sync Participation ${JimbotStorage.emojiMap["ticking"]}"
                    description = "This Is Sync Participation Of ${it.repsMention} For Sync Post ${
                        getMessageLink(interaction.guildId.value, syncMessage)
                    }"
                    color = Color(0x00FF00)
                    field { name = ButtonIds.SyncYes.name }
                    field { name = ButtonIds.SyncNo.name }
                    field { name = ButtonIds.SyncMight.name }
                    field { name = ButtonIds.SyncCan.name }
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }.map { SyncInfo(it) }.toSet()

            interaction.respondPublic {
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

    override suspend fun onButton(context: ButtonContext): Boolean {
        val id = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            return when (id) {
                ButtonIds.SyncYes,
                ButtonIds.SyncNo,
                ButtonIds.SyncMight,
                ButtonIds.SyncCan -> {
                    updateSyncResponse(id)
                    true
                }

                else -> false
            }
        }
    }
}

suspend fun ButtonInteractionCreateEvent.updateSyncResponse(id: ButtonIds) {

    val ack = interaction.deferEphemeralResponse()

    val guild = interaction.message.getGuild()
    val mem = interaction.user.asMember(guild.id)

    val syncDetailsMsg = JimbotStorage.syncMessageResponses[interaction.message.id]
    syncDetailsMsg?.let { infoSet ->
        val repChannel = mem.roleIds.firstOrNull { it in SyncHelper.rolesToChannel.keys }
            ?.let { id -> SyncHelper.rolesToChannel[id]?.let { guild.getChannelOfOrNull<TextChannel>(it) } }
        val syncInfo = infoSet.firstOrNull { it.msg.channel.asChannelOf<TextChannel>() == repChannel }
        syncInfo?.let { si ->
            si.responses.firstNotNullOfOrNull { if (it.value.contains(mem.id)) it.value else null }?.remove(mem.id)
            si.responses[id]?.add(mem.id)
            si.msg.edit {
                val oldEmb = si.msg.embeds[0]
                embeds?.clear()
                embed {
                    title = oldEmb.title
                    description = oldEmb.description
                    color = oldEmb.color
                    timestamp = oldEmb.timestamp
                    si.responses.toList().sortedBy { it.first }.forEach { resp ->
                        field {
                            name = resp.first.n
                            value = resp.second.joinToString { "<@${it.value}>\n" }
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