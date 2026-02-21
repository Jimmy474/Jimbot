package com.jimmy

import com.jimmy.classes.Confirmation
import com.jimmy.database.*
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.annotation.KordExperimental
import dev.kord.common.annotation.KordPreview
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.TextInputStyle
import dev.kord.common.entity.optional.value
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.channel.thread.ThreadChannelCreateEvent
import dev.kord.core.event.gateway.ReadyEvent
import dev.kord.core.event.guild.MemberJoinEvent
import dev.kord.core.event.guild.MemberLeaveEvent
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.PrivilegedIntent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.interaction.*
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import io.github.cdimascio.dotenv.Dotenv
import io.github.cdimascio.dotenv.dotenv
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.slf4j.Logger
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class, KordExperimental::class, KordPreview::class)
fun main() = runBlocking {
    val log = logger()
    val dotenv = dotenv()
    val token = dotenv["DISCORD_TOKEN"] ?: throw Exception("DISCORD_TOKEN not found in .env")

    val jimBot = Kord(token)

    val db = DatabaseFactory.init(
        dotenv["DB_USER"] ?: throw Exception("DB_USER not found in .env"),
        dotenv["DB_PASS"] ?: throw Exception("DB_PASS not found in .env")
    )
    TransactionManager.defaultDatabase = db

    val us = UserService(db)
    us.init()

    val es = EventService(db)
    es.init()

    val sls = ServerLogService(db)
    sls.init()

    val cs = ClanService(db)
    cs.init()

    val modules = module {
        single { jimBot }
        single { ClashAPI(dotenv["CLASH_API_TOKEN"] ?: throw Exception("CLASH_API_TOKEN not found in .env")) }
        single { db }
        single { us }
        single { es }
        single { sls }
        single { cs }
    }

    startKoin {
        printLogger()
        modules(modules)
    }

    JimbotStorage.refreshClansList()

    handleStartCommandArgs(dotenv, jimBot, log)

    initializeJimBotEvents(jimBot, log)

    loadSpotsInfo(jimBot)

    jimBot.login{
        @OptIn(PrivilegedIntent::class)
        intents += Intent.MessageContent + Intent.GuildMembers + Intent.Guilds + Intent.GuildInvites + Intent.GuildPresences
    }
}

private fun initializeJimBotEvents(jimBot: Kord, log: Logger) {
    jimBot.on<MemberJoinEvent> {
        if (member.isBot) return@on
        memberJoinHandler()
    }

    jimBot.on<MemberLeaveEvent> {
        if (user.isBot) return@on
        memberLeaveHandler()
    }

    jimBot.on<ButtonInteractionCreateEvent> {
        if (interaction.user.isBot) return@on
        buttonInteractionHandler()

    }

    jimBot.on<ModalSubmitInteractionCreateEvent> {
        if (interaction.user.isBot) return@on
        modalSubmitHandler()
    }

    jimBot.on<ReactionAddEvent> {
        reactionAddHandler(jimBot)
    }

    jimBot.on<ThreadChannelCreateEvent> {
        threadChannelCreateHandler(log)
    }

    jimBot.on<GuildChatInputCommandInteractionCreateEvent> {
        handleSlashCommands()
    }
}

private suspend fun handleStartCommandArgs(dotenv: Dotenv, jimBot: Kord, log: Logger) {
    if (dotenv["REMOVE_COMMANDS"].toBoolean()) removeAllCommands(jimBot, log)
    if (dotenv["CREATE_COMMANDS"].toBoolean()) createGuildCommands(jimBot, log)
    if (dotenv["LIST_EMOJIS"].toBoolean()) {
        jimBot.on<ReadyEvent> {
            println("Bot is ready. Now trying to locate a specific emoji...\n\n\n")

            val emojis = jimBot.rest.application.getApplicationEmojis(jimBot.selfId).items
            emojis.forEach { emj ->
                emj.id?.let {
                    println("Emoji(${emj.id?.value}, \"${emj.name}\", ${emj.animated.value == true}),")
                }
            }
        }
    }
}

private suspend fun ModalSubmitInteractionCreateEvent.modalSubmitHandler() {
    try {
        when (ModalIds.valueOf(interaction.modalId.uppercase())) {
            EXIT_CONFIRMATION -> {
                processExitCommand()
            }
            NEW_ENTRY_POST -> {
                processNewEntryPost()
            }
        }
    }catch (e: Exception){
        println(e.message)
    }
}

private suspend fun ThreadChannelCreateEvent.threadChannelCreateHandler(log: Logger) {
    if (channel.member != null) {
        log.info("Ignoring event because bot is already a member of thread: {} ({})", channel.name, channel.id)
        return
    }
    log.info("ThreadChannelCreateEvent received for: {} ({})", channel.name, channel.id)
    if (channel.parentId.value == channelsList["entry"]) {
//        processNewEntryPost(channel)
    }
}

private suspend fun ReactionAddEvent.reactionAddHandler(jimBot: Kord) {
    if (emoji.name == "✅" || emoji.name == "❌") {
        val confirmation = when {
            JimbotStorage.trackedApproveConfirmations[messageId] != null ->
                JimbotStorage.trackedApproveConfirmations[messageId]

            JimbotStorage.trackedExitConfirmations[messageId] != null ->
                JimbotStorage.trackedExitConfirmations[messageId]

            else -> null
        }

        if (confirmation != null) {
            val _ = processConfirmation(jimBot, this, confirmation)
        }
    }
}

private suspend fun ButtonInteractionCreateEvent.buttonInteractionHandler() {
    when (ButtonIds.valueOf(interaction.componentId)) {
        ButtonIds.TempRun -> {
            val respond = interaction.deferEphemeralResponse()
            respond.respond { content = "Temp Runner Started" }
            tempRunner(interaction.message)
            respond.delete()
        }

        ButtonIds.TempDelete -> {
            interaction.message.delete()
        }

        ButtonIds.NewEntry -> {
            manageNewEntry()
        }

        ButtonIds.SpotsUp -> {
            manageSpots()
        }

        ButtonIds.SpotsDown -> {
            manageSpots(false)
        }

        ButtonIds.SyncYes -> {
            updateSyncResponse(ButtonIds.SyncYes)
        }

        ButtonIds.SyncNo -> {
            updateSyncResponse(ButtonIds.SyncNo)
        }

        ButtonIds.SyncMight -> {
            updateSyncResponse(ButtonIds.SyncMight)
        }

        ButtonIds.SyncCan -> {
            updateSyncResponse(ButtonIds.SyncCan)
        }

        ButtonIds.ExitReasonSubmit -> return
    }
}

suspend fun processConfirmation(jimBot: Kord, event: ReactionAddEvent, confirmation: Confirmation): Boolean {
    if (event.userId != confirmation.authorizer.id) {
        if (event.userId != jimBot.selfId) event.message.deleteReaction(event.userId, event.emoji)
        return false
    }

    event.message.deleteAllReactions()
    confirmation.getStorageMap().remove(event.messageId)
    confirmation.autoCancelJob.cancel()

    if (event.emoji.name == "✅") {
        confirmation.onConfirm(event.message.asMessage())
    } else {
        confirmation.onDecline(event.message.asMessage())
    }

    return true
}

private suspend fun removeAllCommands(jimBot: Kord, log: Logger) {
    jimBot.rest.interaction.getGuildApplicationCommands(jimBot.selfId, GUILD_ID).forEach {
        jimBot.rest.interaction.deleteGuildApplicationCommand(jimBot.selfId, GUILD_ID, it.id)
        log.info("Removed ${it.name}")
    }
    log.info("Removed All Commands")
}

private suspend fun createGuildCommands(jimBot: Kord, log: Logger) {
//    val include = listOf<CommandType>()
    topCommands
//        .filter { it.commandType in include }
        .forEach { cmd ->
            try {
                jimBot.createGuildChatInputCommand(
                    guildId = GUILD_ID,
                    name = cmd.commandType.n,
                    description = cmd.description
                ) {
                    cmd.commands.forEach { sub ->
                        subCommand(name = sub.subCommandType.n, description = sub.description) {
                            sub.arguments.forEach { arg ->
                                processSubCommandType(arg)
                            }
                        }
                        log.info("Created : ${sub.subCommandType}")
                    }
                }
                log.info("Created Group : ${cmd.commandType}")
            } catch (e: Exception) {
                log.error(e.message)
            }
        }
    log.info("All Commands Created")
}

private fun SubCommandBuilder.processSubCommandType(arg: Argument) {
    when (arg.type) {
        ArgumentType.User -> user(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Role -> role(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Timestamp -> integer(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Clan -> string(arg.name, arg.type.description) {
            required = true
            JimbotStorage.clansList.entries.forEach {
                choice(it.key.uppercase(), it.value.name)
            }
        }

        ArgumentType.Command -> string(arg.name, arg.type.description) {
            CommandType.entries.forEach {
                choice(it.name, it.name)
            }
        }

        ArgumentType.Bool -> boolean(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Count -> integer(arg.name, arg.type.description) {
            required = !arg.optional
            (1L..5L).forEach {
                choice("$it", it)
            }
        }

        ArgumentType.PlayerTag -> string(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.SubCommand -> {
            CommandType.entries.forEach { cmdType ->
                val subcommandsForType =
                    topCommands.firstOrNull { it.commandType == cmdType }?.commands
                        ?: emptyList()

                if (subcommandsForType.isNotEmpty()) {
                    string(cmdType.n, "Choose A Subcommand From ${cmdType.name}") {
                        subcommandsForType.forEach { subCmd ->
                            choice(subCmd.subCommandType.n, subCmd.subCommandType.n)
                        }
                    }
                }
            }
        }

        ArgumentType.String -> string(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Color -> string(arg.name, arg.type.description) {
            minLength = 7
            maxLength = 7
            required = !arg.optional
        }

        ArgumentType.ClanTag -> string(arg.name, arg.type.description) {
            required = !arg.optional
        }

    }
}

private suspend fun ButtonInteractionCreateEvent.manageSpots(add: Boolean = true) {

    val response = interaction.deferEphemeralResponse()

    val clanRoles = setOf(
        roleAliasMap["ll"]!!.id,
        roleAliasMap["lc"]!!.id,
        roleAliasMap["bk"]!!.id,
    )

    val msg = interaction.message
    val th = msg.embeds[0].title?.replaceBefore("TH","")?.removePrefix("TH")?.trim()?.toIntOrNull()
    val role = interaction.user.asMember(msg.getGuild().id).roleIds.firstOrNull { it.value in clanRoles }

    if(role == null){
        response.respond {
            content = "You Are Not In Any Clan. How Did You Even Became A Co-Leader or Leader ???"
        }
        return
    }

    val spot = JimbotStorage.spots.find { it.th == th }
    spot?.let {
        if(add) it.queue.addLast(role)
        else it.queue.remove(role)
        msg.edit {
            embeds?.removeAt(0)
            embed {
                queueEmbed(it)
            }
        }
    }

    response.respond {
        content = "1 Instance Of <@&${role.value}> ${if(add) "Added To" else "Removed  From"} TH$th Queue."
    }
}

fun EmbedBuilder.queueEmbed(info: SpotsInfo){
    title = "${emojiMap["th${info.th}"]} TH${info.th}"
    color = info.color
    field {
        name = "Queue"
        value = info.queue.mapIndexed { i, it -> "$i. <@&${it.value}>" }.joinToString("\n")
    }
    timestamp = Clock.System.now()
}

/*fun startPeriodicRenameTasks(kord: Kord,es: EventService) {
    startLoop(kord, channelsList["raidVE"]!!, es)
    startLoop(kord, channelsList["cgVE"]!!, es)
    startLoop(kord, channelsList["eosVE"]!!, es)
    startLoop(kord, channelsList["cwlVE"]!!, es)
}

fun startLoop(kord: Kord, channel: ULong, es: EventService) {
    kord.launch(Dispatchers.Default) {
        log.info("Started Loop For Channel With ID : $channel")
        while (isActive) {
            val event = es.getEventById(channel)
            if (event == null) {
                log.error("Event Not Found For Channel With ID : $channel")
                return@launch
            }
            if (event.startTs == null) {
                log.error("Event Has No Starting Time : ${event.name}")
                return@launch
            }

            val suffix = dateDiffSuffix(event.hasDuration, event.startTs, event.endTs)
            val targetChannel = kord.getChannel(Snowflake(event.cId))
            if (targetChannel == null) {
                log.error("Event ${event.name} Channel Not Found For Channel With ID : $channel")
                return@launch
            }

            val newName = "${event.name.uppercase(Locale.ROOT)} $suffix"

            val delayDuration = getInitialAlignedDelay(when {
                suffix.contains(Regex("\\d+D \\d+H")) -> 1.hours
                suffix.contains(Regex("\\d+H \\d+M")) -> 10.minutes
                suffix.contains(Regex("\\d+M")) -> 1.minutes
                else -> 1.minutes
            })

            val currentName = targetChannel.data.name.value

            if (currentName != newName) {
                when (targetChannel) {
                    is TextChannel -> targetChannel.edit { name = newName }
                    is VoiceChannel -> targetChannel.edit { name = newName }
                }
                log.info("Changed Name From [$currentName] To [$newName], Next Change At ${getNextChangeTime(delayDuration)}")
            } else {
                log.info("Skipped Renaming, Name Unchanged [$currentName], Next Change At ${getNextChangeTime(delayDuration)}")
            }

            delay(delayDuration)
        }
    }
}*/

suspend fun loadSpotsInfo(jimBot: Kord) {
    val channel = jimBot.getChannelOf<TextChannel>(Snowflake(channelsList["spots"]!!))!!
    channel.messages.collectLatest { msg ->
        if(msg.embeds.isNotEmpty()) {
            val th = msg.embeds[0].title?.replaceBefore("TH","")?.removePrefix("TH")?.trim()?.toIntOrNull()
            th?.let{ th ->
                JimbotStorage.spots.find { it.th == th }?.let { info ->
                    info.msgId = msg.id
                    val queue = msg.embeds[0].fields[0].value.split("\n").filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }?.map {
                        Snowflake(it.replaceBefore("<", "").removePrefix("<@&").removeSuffix(">").trim().toULong())
                    }
                    if(queue != null) info.queue.addAll(queue)
                    info.init = true
                }
            }
        }
    }
    if(JimbotStorage.spots.any{!it.init}){
        JimbotStorage.spots.forEach { info ->
            info.msgId?.let{ channel.deleteMessage(it) }
            val newMsg = channel.createMessage {
                embed {
                    queueEmbed(info)
                }
                actionRow {
                    interactionButton(ButtonStyle.Success, ButtonIds.SpotsUp.name){
                        emoji = DiscordPartialEmoji(name = "🔼")
                    }
                    interactionButton(ButtonStyle.Danger, ButtonIds.SpotsDown.name){
                        emoji = DiscordPartialEmoji(name = "🔽")
                    }
                }
            }
            info.msgId = newMsg.id
            info.init = true
        }
    }
}

suspend fun ButtonInteractionCreateEvent.manageNewEntry(){
    interaction.modal(ModalIds.NEW_ENTRY_POST.name, ModalIds.NEW_ENTRY_POST.n){
        label("Player Tag"){
            description = "Enter Your In Game Player Tag"
            textInput(TextInputStyle.Short,ModalIds.NEW_ENTRY_POST.tInputIds[0]){
                placeholder = "E.g. #1abcd2efg"
                required = true
            }
        }
        label("Age"){
            description = "Enter Your Age"
            textInput(TextInputStyle.Short,ModalIds.NEW_ENTRY_POST.tInputIds[1]){
                placeholder = "E.g. 21"
                required = true
            }
        }
        label("Country"){
            description = "Enter Your Country"
            textInput(TextInputStyle.Short,ModalIds.NEW_ENTRY_POST.tInputIds[2]){
                placeholder = "E.g. United States"
                required = true
            }
        }
        label("Screenshot 1"){
            description = "Upload A Screenshot Of Your In Game Profile Tab"
            fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[3]){
                required = true
            }
        }
        label("Screenshot 2"){
            description = "Upload A Screenshot Of Your Active War Base Layout In Photo Mode"
            fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[4]){
                required = true
            }
        }
        label("Screenshot 3"){
            description = "Upload A Screenshot Of Your Active War Base Selection Screen"
            fileUpload(ModalIds.NEW_ENTRY_POST.tInputIds[5]){
                required = true
            }
        }
    }
}

enum class ButtonIds(val emoji: String){
    TempRun("▶️"),
    TempDelete("🗑"),
    NewEntry("🆕"),
    SpotsUp("🔼"),
    SpotsDown("🔽"),
    SyncYes("✅"),
    SyncNo("❌"),
    SyncMight("⚠️"),
    SyncCan("❔"),
    ExitReasonSubmit("✅");

    val n = "$emoji $name"
}

enum class ModalIds(val tInputIds: List<String>){
    EXIT_CONFIRMATION(listOf("User","Reason")),
    NEW_ENTRY_POST(listOf("PlayerTag","Age","Country","Screenshot1","Screenshot2","Screenshot3"));

    val n = name.lowercase()
}