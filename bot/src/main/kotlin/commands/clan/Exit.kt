package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.FlowStateStore
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.commands.recruitment.createCancellableConfirmation
import com.jimmy.database.PlayerService
import com.jimmy.database.ServerLogService
import com.jimmy.database.UserService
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
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.behavior.reply
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.TextChannel
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.component.option
import dev.kord.rest.builder.message.embed
import generated.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@SlashCommand
@AutoDefer(true)
class Exit(private val store: ExitFlowStore = ExitFlowStore()) : BaseClanCommand() {
    private val pendingModals = ConcurrentHashMap<Snowflake, ExitModalState>()
    override val description: String = "Exits The User From The Clan."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredEphemeral ?: return
        with(context.event) {
            val user = interaction.command.users[ArgumentType.User.n] ?: run {
                response.respond { content = "User is required." }
                return
            }
            val us: UserService by inject(UserService::class.java)
            val dbUser = us.getUserById(user.id.value) ?: run {
                response.respond { content = "User not found." }
                return
            }

            if (dbUser.players.isEmpty()) {
                response.respond {
                    embed {
                        title = "No Player Found"
                        color = Color(0xFF3300)
                        description = "User ${user.mention} Has No Player Associated With Their Account."
                    }
                }
                return
            }

            storePendingModal(interaction.user.id, dbUser.players.map { it.id to it.name })
            response.respond {
                content = "Continue to select the player accounts and exit reason."
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.ExitConfirmation.OPEN_MODAL.id) {
                        label = "Continue"
                    }
                }
            }
        }
    }

    @ButtonHandler("exit_confirmation", "open_modal:📝")
    suspend fun ButtonContext.onOpenExitModal() {
        with(event) {
            val pending = pendingModals.remove(interaction.user.id)
            if (pending == null || pending.expiresAt <= Clock.System.now()) {
                interaction.respondEphemeral { content = "This exit request expired. Please run the command again." }
                return
            }

            interaction.modal(ModalIds.ExitConfirmation.title, ModalIds.ExitConfirmation.id()) {
                label("Player") {
                    description = "All Selected Players Associated With This User Will Be Exited."
                    stringSelect(ModalIds.ExitConfirmation.PLAYER) {
                        pending.players.forEach { [id, playerName] -> option(playerName, id) }
                        allowedValues = 1..pending.players.size
                    }
                }
                label("Reason") {
                    textInput(TextInputStyle.Paragraph, ModalIds.ExitConfirmation.REASON) {
                        placeholder = "Enter The Reason For This Users Exit..."
                        required = true
                    }
                }
            }
        }
    }

    private fun storePendingModal(userId: Snowflake, players: List<Pair<String, String>>) {
        val state = ExitModalState(players, Clock.System.now().plus(5.minutes))
        pendingModals[userId] = state
        CoroutineScope(Dispatchers.Default).launch {
            delay(5.minutes)
            pendingModals.remove(userId, state)
        }
    }

    @ModalHandler("exit_confirmation", ["player", "reason"])
    suspend fun ModalContext.onExitConfirmation() {
        with(event) {
            val response = interaction.deferEphemeralResponse()
            val playerTags = interaction.stringSelects[ModalIds.ExitConfirmation.PLAYER]?.values?.takeIf { it.isNotEmpty() } ?: run {
                response.respond { content = "Select at least one player to exit." }
                return
            }
            val reason = interaction.textInputs[ModalIds.ExitConfirmation.REASON]?.value ?: run {
                response.respond { content = "An exit reason is required." }
                return
            }

            val jimBot: Kord by inject(Kord::class.java)
            val us: UserService by inject(UserService::class.java)
            val ps: PlayerService by inject(PlayerService::class.java)
            val userId = ps.getPlayer(playerTags.first())?.userId ?: run {
                response.respond { content = "The selected player could not be found." }
                return
            }

            val user = jimBot.getUser(Snowflake(userId)) ?: run {
                response.respond {
                    embed {
                        title =
                            "${JimbotStorage.emojiMap["redcross"]} User Id Is Invalid ${JimbotStorage.emojiMap["redcross"]}"
                    }
                }
                return
            }
            val dbUser = us.getUserById(user.id.value) ?: run {
                response.respond { content = "User not found." }
                return
            }
            val playersToBeRemoved = dbUser.players.filter { it.id in playerTags }

            val guildId = interaction.data.guildId.value!!
            val member = user.asMemberOrNull(guildId)

            val newMsg = interaction.channel.createMessage {
                embed {
                    title =
                        "${JimbotStorage.emojiMap["quesclaim"]} **Caution Exiting Player** ${JimbotStorage.emojiMap["quesclaim"]}"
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
                    field {
                        name = "**Players To Be Removed**"
                        value = playersToBeRemoved.joinToString("\n") { (val id, val name1 = name) ->
                            "[$name1 : $id](${getCocPlayerLink(id)}) ~ ${getChocolateTagWithLink(id, "CC")}"
                        }
                    }
                    if (member == null) {
                        field { name = "⚠️ Already Left The Server ⚠️" }
                    }
                    field {
                        value = "-# Window To Respond Closes <t:${Clock.System.now().plus(30.seconds).epochSeconds}:R>"
                    }
                    timestamp = Clock.System.now()
                    footer {
                        icon = interaction.user.avatar?.cdnUrl?.toUrl()
                        text = interaction.user.username
                    }
                }
                actionRow {
                    interactionButton(ButtonStyle.Success, ButtonIds.ExitConfirmation.YES.id) { label = ButtonIds.ExitConfirmation.YES.title }
                    interactionButton(ButtonStyle.Danger, ButtonIds.ExitConfirmation.CANCEL.id) { label = ButtonIds.ExitConfirmation.CANCEL.title }
                }
            }

            response.respond {
                content =
                    "Exiting User ${user.mention} Confirmation Required. Please React Appropriately To The Above Embed."
            }

            val job = createCancellableConfirmation(newMsg, store)


            store.put(
                newMsg.id,
                ExitConfirmation(interaction.user.asMember(guildId), job, user, member, dbUser, playerTags, reason)
            )
            return
        }
    }

//    override suspend fun onButton(context: ButtonContext): Boolean {
//        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
//        with(context.event) {
//            return when (bId) {
//                ExitYes,
//                ExitCancel -> {
//                    store.get(interaction.message.id)?.let { processConfirmation(bId, it) } ?: false
//                }
//
//                else -> false
//            }
//        }
//
//    }

    @ButtonHandler("exit_confirmation","yes:✅")
    suspend fun ButtonContext.onExitYes(): Boolean{
        with(event){
            return store.get(interaction.message.id)?.let { processConfirmation(ButtonIds.ExitConfirmation.YES, it) } ?: false
        }
    }

    @ButtonHandler("exit_confirmation","cancel:❌")
    suspend fun ButtonContext.onExitCancel(): Boolean{
        with(event){
            return store.get(interaction.message.id)?.let { processConfirmation(ButtonIds.ExitConfirmation.CANCEL, it) } ?: false
        }
    }

}

suspend fun confirmExit(msg: Message, ec: ExitConfirmation) {

    val procEmbed = msg.reply {
        embed {
            title = "${JimbotStorage.emojiMap["sloading"]} Processing Please Wait ..."
            color = Color(0xAAFF00)
        }
    }

    val us: UserService by inject(UserService::class.java)
    val ps: PlayerService by inject(PlayerService::class.java)

    val serverLogService: ServerLogService by inject(ServerLogService::class.java)
    val oldName = ec.member?.nickname ?: ec.user.username

    val removingAll = ec.dbUser.players.size == ec.playersToRemove.size
    if (removingAll) {
        val _ = us.exitUser(ec.user.id.value)
        ec.member?.let { mem ->
            mem.roleIds.forEach {
                mem.removeRole(
                    it,
                    "Exiting User From Alliance, Therefor They Are Not Allowed To Have Privileged Roles."
                )
            }

            mem.addRole(Snowflake(roleAliasMap["newLns"]!!.id))
            mem.addRole(Snowflake(roleAliasMap["reApp"]!!.id))
            mem.edit {
                nickname = "RE ~ ${nickname?.split("~")[1]?.trim() ?: mem.username}"
            }
        }
    } else {
        ec.playersToRemove.forEach { playerTag ->
            ps.exitClan(playerTag)?.let { (val mainRole, val staffRole, val repRole) ->
                ec.member?.let {
                    it.removeRole(Snowflake(mainRole))
                    it.removeRole(Snowflake(repRole))
                    it.removeRole(Snowflake(staffRole))
                }
            }
        }
        ec.member?.let {
            manageRoleGroupSeparators(it, "Clan")
            manageRoleGroupSeparators(it, "Rep")
            manageRoleGroupSeparators(it, "Staff")
            manageNickname(it)
        }
    }


    val _ = serverLogService.logUserExit(
        userId = ec.user.id.value,
        authorizerId = ec.authorizer.id.value,
        reason = ec.reason,
    )

    msg.channel.createEmbed {
        title =
            "${JimbotStorage.emojiMap["greentick"]} **Player $oldName Exited Successfully** ${JimbotStorage.emojiMap["greentick"]}"
        color = Color(0x88FF00)
        description =
            "Player(s) ${ec.playersToRemove.joinToString()} Has/Have Been Exited From Their Clans And Relevant Roles Are Removed."
        if (removingAll) {
            field {
                name = "Re Apply"
                value = "The Player Has Been Given The Re Apply Role."
            }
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
            value = ec.playersToRemove.joinToString("\n") {
                "[$it](${getCocPlayerLink(it)}) ~ ${getChocolateTagWithLink(it, "CC")}"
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

private data class ExitModalState(val players: List<Pair<String, String>>, val expiresAt: Instant)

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