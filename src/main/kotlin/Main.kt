package com.jimmy

import com.jimmy.classes.Confirmation
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.clan.ClanEmbedsCommand
import com.jimmy.commands.clan.EnterCommand
import com.jimmy.commands.clan.ExitCommand
import com.jimmy.commands.help.*
import com.jimmy.commands.leadership.GatekeeperCommand
import com.jimmy.commands.leadership.HierarchyCommand
import com.jimmy.commands.leadership.RsRoleCommand
import com.jimmy.commands.leadership.StaffCommand
import com.jimmy.commands.management.NewClanCommand
import com.jimmy.commands.management.RefreshTemplatesCommand
import com.jimmy.commands.management.THUpgradesCommand
import com.jimmy.commands.management.TempCommand
import com.jimmy.commands.player.*
import com.jimmy.commands.recruitment.*
import com.jimmy.commands.sync.RepCommand
import com.jimmy.commands.sync.SyncPostCommand
import com.jimmy.database.*
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.annotation.KordExperimental
import dev.kord.common.annotation.KordPreview
import dev.kord.common.entity.ChannelType
import dev.kord.common.entity.optional.value
import dev.kord.core.Kord
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.suggestString
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.entity.interaction.UserOptionValue
import dev.kord.core.event.gateway.ReadyEvent
import dev.kord.core.event.guild.MemberJoinEvent
import dev.kord.core.event.guild.MemberLeaveEvent
import dev.kord.core.event.interaction.AutoCompleteInteractionCreateEvent
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.PrivilegedIntent
import dev.kord.rest.builder.interaction.*
import io.github.cdimascio.dotenv.Dotenv
import io.github.cdimascio.dotenv.dotenv
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.java.KoinJavaComponent.inject
import org.slf4j.Logger

@OptIn(ExperimentalCoroutinesApi::class, KordExperimental::class, KordPreview::class)
fun main() = runBlocking {
    val log = logger()
    val dotenv = dotenv()
    val token = dotenv["DISCORD_TOKEN"] ?: throw Exception("DISCORD_TOKEN not found in .env")

    val jimBot = Kord(token)

    val db = DatabaseFactory.init(
        dotenv["DB_URL"] ?: throw Exception("DB_URL not found in .env"),
        dotenv["DB_USER"] ?: throw Exception("DB_USER not found in .env"),
        dotenv["DB_PASS"] ?: throw Exception("DB_PASS not found in .env")
    )
    TransactionManager.defaultDatabase = db

    val us = UserService(db)
    val es = EventService(db)
    val sls = ServerLogService(db)
    val cs = ClanService(db)
    val ps = PlayerService(db)

    val commandRouter = CommandRouter(
        listOf(
            //help
            ListAllCommandsCommand(),
            ListGroupCommandsCommand(),
            SubCommandCommand(),
            LazyCWLCommand(),
            WhatIsFwaCommand(),
            RulesCommand(),
            ReqsCommand(),

            //clan
            ClanEmbedsCommand(),
            EnterCommand(),
            ExitCommand(),

            //leadership
            HierarchyCommand(),
            GatekeeperCommand(),
            RsRoleCommand(),
            StaffCommand(),

            //management
            NewClanCommand(),
            TempCommand(),
            RefreshTemplatesCommand(),
            THUpgradesCommand(),

            //player
            M1Command(),
            ProfileCommand(),
            THUpdateCommand(),
            WarWeightCommand(),
            LinkCommand(),
            WarWeightListCommand(),

            //recruitment
            ApproveCommand(),
            CCommand(),
            HelloCommand(),
            RestartCommand(),
            ApplyCommand(),
            SpotsInitiateCommand(),
            UnqualifyCommand(),
            FWABaseCommand(),

            //sync
            RepCommand(),
            SyncPostCommand(),
        )
    )

    val modules = module {
        single { jimBot }
        single { ClashAPI(dotenv["CLASH_API_TOKEN"] ?: throw Exception("CLASH_API_TOKEN not found in .env")) }
        single { db }
        single { us }
        single { es }
        single { sls }
        single { cs }
        single { ps }
        single { commandRouter }
    }

    startKoin {
        printLogger()
        modules(modules)
    }

    JimbotStorage.initialize()

    handleStartCommandArgs(dotenv, jimBot, log)

    initializeJimBotEvents(jimBot)

    loadSpotsInfo(jimBot.getGuild(GUILD_ID))

    jimBot.login{
        @OptIn(PrivilegedIntent::class)
        intents += Intent.MessageContent + Intent.GuildMembers + Intent.Guilds + Intent.GuildInvites + Intent.GuildPresences
    }
}

private fun initializeJimBotEvents(jimBot: Kord) {

    val commandRouter by inject<CommandRouter>(CommandRouter::class.java)
    commandRouter.initialize(jimBot)

    jimBot.on<MemberJoinEvent> {
        if (member.isBot) return@on
        memberJoinHandler()
    }

    jimBot.on<MemberLeaveEvent> {
        if (user.isBot) return@on
        memberLeaveHandler()
    }

    jimBot.on<AutoCompleteInteractionCreateEvent> {
        handleAutoCompleteArguments()
    }
}

private suspend fun handleStartCommandArgs(dotenv: Dotenv, jimBot: Kord, log: Logger) {
    if (dotenv["REMOVE_COMMANDS"].toBoolean()) removeAllCommands(jimBot, log)
    if (dotenv["CREATE_COMMANDS"].toBoolean()) createGuildCommands(jimBot, log)
    if (dotenv["LIST_EMOJIS"].toBoolean()) {
        jimBot.on<ReadyEvent> {
            log.info("Bot is ready. Now trying to locate a specific emoji...\n\n\n")

            val emojis = jimBot.rest.application.getApplicationEmojis(jimBot.selfId).items
            emojis.forEach { emj ->
                emj.id?.let {
                    log.info("Emoji(${emj.id?.value}, \"${emj.name}\", ${emj.animated.value == true}),")
                }
            }
        }
    }
}

suspend fun ButtonInteractionCreateEvent.processConfirmation(id: ButtonIds, confirmation: Confirmation): Boolean {
    interaction.message.removeActionRows()
    interaction.message.edit {
        embeds?.get(0)?.fields?.removeLast()
    }
    confirmation.getStorageMap().remove(interaction.message.id)
    confirmation.autoCancelJob.cancel()

    if (id.emoji == "✅") {
        confirmation.onConfirm(interaction.message)
    } else if (id.emoji == "❌") {
        confirmation.onDecline(interaction.message)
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
    val commandRouter by inject<CommandRouter>(CommandRouter::class.java)
    commandRouter.modules.groupBy { it.root }
//        .filter { it.key in listOf<CommandType>() }
        .forEach { cmd ->
            try {
                jimBot.createGuildChatInputCommand(
                    guildId = GUILD_ID,
                    name = cmd.key.n,
                    description = cmd.key.description
                ) {
                    cmd.value.forEach { sub ->
                        subCommand(name = sub.sub.n, description = sub.getDescription()) {
                            sub.arguments.forEach { arg ->
                                processSubCommandType(arg)
                            }
                        }
                        log.info("Created : ${sub.sub}")
                    }
                }
                log.info("Created Group : ${cmd.key}")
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

        ArgumentType.Integer -> integer(arg.name, arg.type.description) {
            required = !arg.optional
        }

        ArgumentType.Clan -> string(arg.name, arg.type.description) {
            required = !arg.optional
            JimbotStorage.clansMap.entries.forEach {
                choice(it.key.uppercase(), it.value.name)
            }
        }

        ArgumentType.TownHall -> integer(arg.name, arg.type.description) {
            required = !arg.optional
            (13L..18L).forEach {
                choice("TH$it", it)
            }
        }

        ArgumentType.Command -> string(arg.name, arg.type.description) {
            required = !arg.optional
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

        ArgumentType.SubCommand -> string(arg.name, arg.type.description) {
            required = !arg.optional
            autocomplete = true
        }

        ArgumentType.Player -> string(arg.name, arg.type.description) {
            required = !arg.optional
            autocomplete = true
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

        ArgumentType.Channel -> channel(arg.name, arg.type.description) {
            required = !arg.optional
            channelTypes = listOf(ChannelType.GuildText, ChannelType.GuildVoice)
        }

        ArgumentType.Category -> channel(arg.name, arg.type.description) {
            required = !arg.optional
            channelTypes = listOf(ChannelType.GuildCategory)
        }

    }
}

suspend fun AutoCompleteInteractionCreateEvent.handleAutoCompleteArguments() {
    val log = logger()
    val cmd = Enum.valueOfOrNull<CommandType>(interaction.command.rootName) ?: run {
        log.info("${interaction.command.rootName} is not a valid command type")
        return
    }
    val subCmd = Enum.valueOfOrNull<SubCommandType>((interaction.command as SubCommand).name) ?: run {
        log.info("${(interaction.command as SubCommand).name} is not a valid subcommand type")
        return
    }

    when (cmd) {
        Help if subCmd == SubCommandType.SubCommand -> {
            val userInput = interaction.focusedOption.value
            val commandRouter by inject<CommandRouter>(CommandRouter::class.java)

            val matches = commandRouter.modules
                .filter { it.sub.name.startsWith(userInput, ignoreCase = true) }
                .take(25)
                .sortedBy { it.sub.name }.toMutableList()

            if (matches.size < 25) {
                matches += commandRouter.modules.filterNot { it in matches }
                    .filter { it.sub.name.contains(userInput, ignoreCase = true) }.take(25 - matches.size)
                    .sortedBy { it.sub.name }
            }

            interaction.suggestString {
                matches.forEach { cmd ->
                    choice(cmd.sub.name, cmd.sub.name)
                }
            }
            return
        }

        CommandType.Player if subCmd == WarWeight -> {
            val user = (interaction.command.options[ArgumentType.User.n] as? UserOptionValue)?.value ?: run {
                interaction.suggestString { choice("Select User First", "-") }
                return
            }

            val us by inject<UserService>(UserService::class.java)
            val dbUser = us.getUserById(user.value) ?: run {
                interaction.suggestString { choice("User Not Found", "-") }
                return
            }
            interaction.suggestString {
                dbUser.players.forEach {
                    choice(it.id, it.id)
                }
            }
        }

        else -> log.info("$cmd and $subCmd are not valid subcommands for autocomplete")
    }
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

enum class ButtonIds(val emoji: String){
    WWListNextPage("▶️"),
    WWListPrevPage("◀️"),
    WWListRefresh("🔄"),
    TempRun("▶️"),
    TempDelete("🗑"),
    NewEntry("🆕"),
    SpotsUp("🔼"),
    SpotsDown("🔽"),
    SyncYes("✅"),
    SyncNo("❌"),
    SyncMight("⚠️"),
    SyncCan("❔"),
    ExitYes("✅"),
    ExitCancel("❌"),
    ApproveYes("✅"),
    ApproveCancel("❌"),
    ;

    val n = "$emoji $name"
}

enum class ModalIds(val tInputIds: List<String>){
    EXIT_CONFIRMATION(listOf("User", "Player", "Reason")),
    NEW_ENTRY_POST(listOf("PlayerTag", "AgeCountry", "Screenshot1", "Screenshot2", "Screenshot3"));

    val n = name.lowercase()
}

