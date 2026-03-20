package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.FlowStateStore
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.*
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@SlashCommand
class Approve(private val store: ApproveFlowStore = ApproveFlowStore()) : BaseRecruitmentCommand() {
    override val description: String = "Approves Player After Verification. Use Only If All Details Are Verified."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Bool, name = "force"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val validChannel = interaction.channel.asChannelOfOrNull<TextChannelThread>()
            val force = interaction.command.booleans["force"] ?: false
            when {
                (validChannel == null || validChannel.parentId.value != channelsList["entry"]) -> "Not Allowed"
                (validChannel.appliedTags.any { tag ->
                    tag in tagList.entries.filter { it.key.startsWith("th") }.map { Snowflake(it.value) }
                }) -> "Already Approved"

                else -> null
            }?.let {
                interaction.respondPublic {
                    embed {
                        title = it
                        color = Color(0xFF3300)
                        description =
                            "`Approve` Command Can Only Be Used In Forum Posts Where The Entry Process Is Not Approved Yet."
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
            val mem = validChannel.guild.getMember(
                Snowflake(
                    validChannel.getMessageOrNull(validChannel.id)?.content?.removeSurrounding(
                        "<@",
                        ">"
                    )?.toULongOrNull() ?: return
                )
            )

            val clashApi: ClashAPI by inject(ClashAPI::class.java)

            val player = clashApi.getPlayer(playerTag)

            val newMsg = interaction.channel.createMessage {
                content = "Are You Sure You Want To ${if (force) "Force " else ""}Approve ${mem.mention} ?"
                embed {
                    title = "${player.name} | $playerTag"
                    description =
                        "[Chocolate Clash ${JimbotStorage.emojiMap["magnifying"]}](${getChocolateLink(playerTag)})"
                    color = Color(0x85FFC7)
                    field { value = "Make Sure FWA Base Is Correct And Check CC Before You Confirm." }
                    field {
                        value = "-# Window To Respond Closes <t:${Clock.System.now().plus(30.seconds).epochSeconds}:R>"
                    }
                    authorFooter()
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

            val job = createCancellableConfirmation(newMsg, store)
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

fun <T : Any> createCancellableConfirmation(newMsg: Message, store: FlowStateStore<T>): Job =
    CoroutineScope(Dispatchers.Default).launch {
        delay(30.seconds)
        store.get(newMsg.id)?.let {
            store.remove(newMsg.id)
            newMsg.removeActionRows()
            newMsg.edit {
                embeds = mutableListOf()
                embed {
                    title = "Timed Out"
                    description = "Confirmation Timed Out After 30s."
                }
            }
        }
    }

suspend fun approveCommandConfirmed(msg: Message, checkPlayer: CheckPlayer) {
    val us: UserService by inject(UserService::class.java)
    val ps: PlayerService by inject(PlayerService::class.java)

    updateMemberRoleGroup(checkPlayer.targetMember, "app", "New", true)
    updateMemberRoleGroup(checkPlayer.targetMember, "th${checkPlayer.player.townHallLevel}", "TH")

    val _ = us.approveUser(checkPlayer.targetMember.id.value)
    val _ =
        ps.addPlayer(checkPlayer.player.tag.withPrefix("#"), checkPlayer.player.name, checkPlayer.targetMember.id.value)

    msg.channel.asChannelOf<TextChannelThread>().edit {
        tagList["th${checkPlayer.player.townHallLevel}"]?.let {
            applyTag(Snowflake(it))
        } ?: run {
            msg.channel.createMessage {
                content = "{${roleAliasMap["gate"]!!.mention} Unknown Town Hall Detected"
            }
            logger().warn("Unknown Town Hall Detected ${msg.channelId.value}")
            applyTag(Snowflake(tagList["miss"]!!))
        }
    }

    msg.channel.createEmbed {
        title = "Approval Successful"
        color = Color(0x00FF88)
        description =
            "${JimbotStorage.emojiMap["greentick"]} Player (${checkPlayer.player.name} | ${checkPlayer.player.tag}) Approved And Linked To Discord Account ${checkPlayer.targetMember.mention}"
    }

    val peak = JimbotStorage.spots.firstOrNull { it.th == checkPlayer.player.townHallLevel }?.queue?.firstOrNull()
    val clan = JimbotStorage.clansList.firstOrNull { it.mainRole == peak?.value }

    checkPlayer.entryPost.createMessage {
        content = "Welcome To The Community ${checkPlayer.targetMember.mention}"
        embed {
            color = Color(0x00FF88)
            title =
                "${JimbotStorage.emojiMap["confetti"]} Congratulations, You Are Now Part Of ${JimbotStorage.SERVER_NAME_WITH_EMOJI} Family ${JimbotStorage.emojiMap["confetti"]}"
            description = JimbotStorage.data.approved
            authorFooter(checkPlayer.authorizer)
        }
        clan?.let {
            embed {
                title = "Potential Recruit"
                color = Color(0x00FF88)
                description =
                    "<@${clan.leader.id}> The Newly Approved Member ${checkPlayer.targetMember.mention} Matches The Town Hall You Were Looking For."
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