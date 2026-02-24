package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.classes.ExitConfirmation
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.FlowStateStore
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ServerLogService
import com.jimmy.database.UserService
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.getChannelOf
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.reply
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

class ExitCommand(
    private val store: ExitFlowStore = ExitFlowStore()
) : BaseClanCommand() {
    override val sub: SubCommandType = Exit
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.users[ArgumentType.User.n] ?: return

            interaction.modal("Exit Confirmation", ModalIds.EXIT_CONFIRMATION.name) {
                label("User") {
                    userSelect(ModalIds.EXIT_CONFIRMATION.tInputIds[0]) {
                        placeholder = "Select The User To Exit..."
                        defaultUsers += user.id
                    }
                }
                label("Reason") {
                    textInput(TextInputStyle.Paragraph, ModalIds.EXIT_CONFIRMATION.tInputIds[1]) {
                        placeholder = "Enter The Reason For This Users Exit..."
                        required = true
                    }
                }
            }
        }
    }

    override suspend fun onModal(context: ModalContext): Boolean {
        if (Enum.valueOfOrNull<ModalIds>(context.event.interaction.modalId) != ModalIds.EXIT_CONFIRMATION) return false

        with(context.event) {
            processExitCommand()
            return true
        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            return when (bId) {
                ExitYes,
                ExitCancel -> {
                    store.get(interaction.message.id)?.let { processConfirmation(bId, it) } ?: false
                }

                else -> false
            }
        }

    }

    suspend fun ModalSubmitInteractionCreateEvent.processExitCommand() {
        val userId = interaction.userSelects[ModalIds.EXIT_CONFIRMATION.tInputIds[0]]!!.valueIds[0]
        val reason = interaction.textInputs[ModalIds.EXIT_CONFIRMATION.tInputIds[1]]!!.value!!

        val jimBot: Kord by inject(Kord::class.java)
        val us: UserService by inject(UserService::class.java)
        val clashApi: ClashAPI by inject(ClashAPI::class.java)

        val user = jimBot.getUser(userId)

        if (user == null) {
            interaction.respondEphemeral {
                embed { title = "${emojiMap["redcross"]} User Id Is Invalid ${emojiMap["redcross"]}" }
            }
            return
        }

        val guildId = interaction.data.guildId.value!!
        val member = user.asMemberOrNull(guildId)

        val newMsg = interaction.channel.createMessage {
            embed {
                title = "${emojiMap["quesclaim"]} **Caution Exiting Player** ${emojiMap["quesclaim"]}"
                color = Color(0xFF8800)
                field {
                    inline = true
                    name = "**Name**"
                    value = member?.nickname ?: user.username
                }
                field {
                    inline = true
                    name = "**Id**"
                    value = "${user.id.value}"
                }
                field {
                    name = "**Reason**"
                    value = reason
                }
                if (member == null) {
                    field { name = "⚠️ Already Left The Server ⚠️" }
                }
                field { value = "-# ${interaction.user.mention} Have **30 Seconds** To Respond" }
                timestamp = Clock.System.now()
                footer {
                    icon = interaction.user.avatar?.cdnUrl?.toUrl()
                    text = interaction.user.username
                }
            }
            actionRow {
                interactionButton(ButtonStyle.Success, ButtonIds.ExitYes.name) { label = "Confirm" }
                interactionButton(ButtonStyle.Danger, ButtonIds.ExitCancel.name) { label = "Cancel" }
            }
        }

        val job = CoroutineScope(Dispatchers.Default).launch {
            delay(30.seconds)
            store.get(newMsg.id)?.let {
                store.remove(newMsg.id)
                newMsg.removeActionRows()
                interaction.channel.createEmbed {
                    title = "Timed Out"
                    description = "Exit Confirmation Timed Out After 30s."
                }
            }
        }

        val dbUser = us.getUserById(user.id.value)!!

        val firstTag = dbUser.tags.firstOrNull() ?: run {
            interaction.channel.createEmbed {
                title = "No Tags Found"
                color = Color(0xFF3300)
                description = "User ${user.mention} Has No Tags Associated With Their Account."
            }
            return
        }
        store.put(
            newMsg.id,
            ExitConfirmation(
                user,
                member,
                dbUser,
                clashApi.getPlayer(firstTag),
                interaction.user.asMember(guildId),
                reason,
                job
            )
        )
        return

    }

}

suspend fun confirmExit(msg: Message, ec: ExitConfirmation) {

    val procEmbed = msg.reply {
        embed {
            title = "${emojiMap["sloading"]} Processing Please Wait ..."
            color = Color(0xAAFF00)
        }
    }

    val serverLogService: ServerLogService by inject(ServerLogService::class.java)
    val oldName = ec.member?.nickname ?: ec.user.username

    ec.member?.let { mem ->
        val roleIds = mem.roleIds.map { it.value }
        rolesList.forEach { ri ->
            if (ri.id in roleIds) mem.removeRole(Snowflake(ri.id))
        }

        mem.addRole(Snowflake(roleAliasMap["newLns"]!!.id))
        mem.addRole(Snowflake(roleAliasMap["reApp"]!!.id))
        mem.edit {
            nickname = "RE ~ ${nickname?.split("~")[1]?.trim() ?: mem.username}"
        }
    }

    val _ = serverLogService.logUserExit(
        userId = ec.user.id.value,
        authorizerId = ec.authorizer.id.value,
        reason = ec.reason,
    )

    msg.channel.createEmbed {
        title = "${emojiMap["greentick"]} **Player $oldName Exited Successfully** ${emojiMap["greentick"]}"
        color = Color(0x88FF00)
        description = "Player $oldName Has Been Exited From All Clans And All Roles Are Removed."
        field {
            name = "Re Apply"
            value = "The Player Has Been Given The Re Apply Role And Moved To <#${channelsList["reApp"]}>"
        }
        authorFooter(ec.authorizer)
    }

    val exitChannel = msg.getGuild().getChannelOf<TextChannel>(Snowflake(channelsList["exitLog"]!!))
    exitChannel.createEmbed {
        title = "$oldName Has Been Exited"
        color = getRandomColor()
        ec.user.avatar?.cdnUrl?.toUrl()?.let {
            thumbnail {
                url = it
            }
        }
        field {
            inline = true
            name = "__**Discord Name**__"
            value = ec.user.username
        }
        field {
            inline = true
            name = "__**Discord ID**__"
            value = "${ec.user.id.value}"
        }
        field {
            name = "Reason"
            value = ec.reason
        }
        field {
            name = "__**Player Tag(s)**__ ~ __**Chocolate Clash**__"
            value = ec.dbUser.tags.joinToString("\n") {
                "[${it}](${getCocPlayerLink(it)}) ~ ${getChocolateTagWithLink(it, "CC")}"
            }
        }
        field {
            name = "__**Join Date**__"
            value = ec.member?.joinedAt?.epochSeconds?.let {
                "<t:$it:f> • <t:$it:R>"
            } ?: "User Not In The Server"
        }
        timestamp = Clock.System.now()
        authorFooter(ec.authorizer)
    }

    procEmbed.delete()
}

class ExitFlowStore : FlowStateStore<ExitConfirmation> {

    override fun put(key: Snowflake, state: ExitConfirmation) {
        JimbotStorage.trackedExitConfirmations[key] = state
    }

    override fun get(key: Snowflake): ExitConfirmation? {
        return JimbotStorage.trackedExitConfirmations[key]
    }

    override fun remove(key: Snowflake) {
        JimbotStorage.trackedExitConfirmations.remove(key)
    }
}