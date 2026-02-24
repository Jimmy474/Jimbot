package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.classes.CheckPlayer
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.FlowStateStore
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.UserService
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

class ApproveCommand(
    private val store: ApproveFlowStore = ApproveFlowStore()
) : BaseRecruitmentCommand() {
    override val sub: SubCommandType = Approve

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val validChannel = interaction.channel.asChannelOfOrNull<TextChannelThread>()
            val force = interaction.command.booleans["force"] ?: return
            when {
                (validChannel == null || validChannel.parentId.value != channelsList["entry"]) -> "Not Allowed"
                (validChannel.appliedTags.contains(Snowflake(tagList["comp"]!!))) -> "Already Completed"
                else -> null
            }?.let {
                interaction.respondPublic {
                    embed {
                        title = it
                        color = Color(0xFF3300)
                        description =
                            "`Approve` Command Can Only Be Used In Forum Posts Where The Entry Process Is Not Completed Yet."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            }

            if (!force && validChannel!!.appliedTags.contains(Snowflake(tagList["miss"]!!))) {
                interaction.respondPublic {
                    embed {
                        title = "Missing Requirements"
                        color = Color(0xFF3300)
                        description = "The User Has Missing Requirements,\n" +
                                "* To Re Check The Requirements Run `/restart` Command In The Players Entry Post Thread\n" +
                                "* After Re Verification\n" +
                                "> * If The Player Has Passed The Check Run The `/approve` Command In The Same Thread\n" +
                                "> * If The Player Has Failed Give Them More Time And Re Check Later\n" +
                                "* To Force Approve Them Use `/approve` Command With Force option as True In The Same Thread"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            } // Missing Reqs

            val playerTag = validChannel!!.name.split(" | ")[1].trim().let { if (it.startsWith('#')) it else "#$it" }
            val mem = validChannel.owner.asMember(validChannel.guildId)

            val clashApi: ClashAPI by inject(ClashAPI::class.java)

            val player = clashApi.getPlayer(playerTag)

            val newMsg = interaction.channel.createMessage {
                content = "Are You Sure You Want To ${if (force) "Force " else ""}Approve ${mem.mention} ?"
                embed {
                    title = "${player.name} | $playerTag"
                    description = "[Chocolate Clash ${emojiMap["magnifying"]}](${getChocolateLink(playerTag)})"
                    color = Color(0x85FFC7)
                    field {
                        name = "Make Sure FWA Base Is Correct And Check CC Before You Confirm."
                    }
                    field { value = "-# You Have **30 Seconds** To Respond" }
                }
                actionRow {
                    interactionButton(ButtonStyle.Success, ButtonIds.ApproveYes.name) { label = "Confirm" }
                    interactionButton(ButtonStyle.Danger, ButtonIds.ApproveCancel.name) { label = "Cancel" }
                }
            }

            interaction.respondEphemeral {
                content =
                    "Approving User ${mem.mention} Confirmation Required. Please React Appropriately To The Above Embed."
            }

            val job = CoroutineScope(Dispatchers.Default).launch {
                delay(30.seconds)
                store.get(newMsg.id)?.let {
                    store.remove(newMsg.id)
                    newMsg.removeActionRows()
                    interaction.channel.createEmbed {
                        title = "Timed Out"
                        description = "Approve Confirmation Timed Out After 30s."
                    }
                }
            }
            store.put(newMsg.id, CheckPlayer(interaction.user, job, player, mem, validChannel))
        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            return when (bId) {
                ApproveYes,
                ApproveCancel -> {
                    store.get(interaction.message.id)?.let { processConfirmation(bId, it) } ?: false
                }

                else -> false
            }
        }
    }
}

suspend fun approveCommandConfirmed(msg: Message, checkPlayer: CheckPlayer) {
    val us: UserService by inject(UserService::class.java)

    updateMemberRoleGroup(checkPlayer.targetMember, "app", "New", true)
    updateMemberRoleGroup(checkPlayer.targetMember, "th${checkPlayer.player.townHallLevel}", "TH")

    val _ = us.approveUser(checkPlayer.targetMember.id.value, checkPlayer.player.tag)

    msg.channel.asChannelOf<TextChannelThread>().edit {
        applyTag(Snowflake(tagList["comp"]!!))
    }

    msg.channel.createEmbed {
        title = "Approval Successful"
        color = Color(0x00FF88)
        description =
            "${emojiMap["greentick"]} Player (${checkPlayer.player.name} | ${checkPlayer.player.tag}) Approved And Linked To Discord Account ${checkPlayer.targetMember.mention}"
    }

    val appChannel = checkPlayer.authorizer.guild.getChannel(Snowflake(channelsList["approved"]!!)) as TextChannel
    val peak = JimbotStorage.spots.firstOrNull { it.th == checkPlayer.player.townHallLevel }?.queue?.firstOrNull()
    val clan = JimbotStorage.clansList.firstNotNullOfOrNull { if (it.value.mainRole == peak?.value) it.value else null }

    appChannel.createMessage {
        content = "Welcome To The Community ${checkPlayer.targetMember.mention}"
        embed {
            color = Color(0x00FF88)
            title =
                "${emojiMap["confetti"]} Congratulations, You Are Now Part Of $SERVER_NAME_WITH_EMOJI Family ${emojiMap["confetti"]}"
            description = injectEmoji(APPROVED_MESSAGE)
            authorFooter(checkPlayer.authorizer)
        }
        clan?.let {
            embed {
                title = "Potential Recruit"
                color = Color(0x00FF88)
                description =
                    "<@${clan.leader.id}> The Newly Approved Member ${checkPlayer.targetMember.mention} Matches The Town Hall You Were Looking For."
                field {
                    name = "Entry Info"
                    value = checkPlayer.entryPost.mention
                }
                timestamp = Clock.System.now()
            }
        }
    }
}

class ApproveFlowStore : FlowStateStore<CheckPlayer> {
    override fun put(key: Snowflake, state: CheckPlayer) {
        JimbotStorage.trackedApproveConfirmations[key] = state
    }

    override fun get(key: Snowflake): CheckPlayer? {
        return JimbotStorage.trackedApproveConfirmations[key]
    }

    override fun remove(key: Snowflake) {
        JimbotStorage.trackedApproveConfirmations.remove(key)
    }
}