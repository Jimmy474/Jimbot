package com.jimmy

import com.jimmy.classes.ArgumentType
import com.jimmy.classes.Confirmation
import com.jimmy.classes.GUILD_ID
import com.jimmy.classes.logger
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.DiscordCommandRegistrar
import com.jimmy.commands.player.WarWeight
import com.jimmy.commands.recruitment.loadSpotsInfo
import com.jimmy.database.*
import com.jimmy.database.Players.name
import com.jimmy.klash.api.KlashAPI
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.suggestString
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.entity.interaction.UserOptionValue
import dev.kord.core.event.guild.MemberJoinEvent
import dev.kord.core.event.guild.MemberLeaveEvent
import dev.kord.core.event.interaction.AutoCompleteInteractionCreateEvent
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.PrivilegedIntent
import generated.ButtonIds
import io.github.cdimascio.dotenv.dotenv
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.ExperimentalDatabaseMigrationApi
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.java.KoinJavaComponent.inject
import org.slf4j.LoggerFactory

@Suppress("UnnecessaryOptInAnnotation")
@OptIn(ExperimentalDatabaseMigrationApi::class)
fun main() = runBlocking {
    val dotenv = dotenv()
    val token = dotenv["DISCORD_TOKEN"] ?: throw Exception("DISCORD_TOKEN not found in .env")
    val jimBot = Kord(token)

    val db = DatabaseFactory.init(
        dotenv["DB_URL"] ?: throw Exception("DB_URL not found in .env"),
        dotenv["DB_USER"] ?: throw Exception("DB_USER not found in .env"),
        dotenv["DB_PASS"] ?: throw Exception("DB_PASS not found in .env")
    )
    TransactionManager.defaultDatabase = db

//    transaction {
//        MigrationUtils.generateMigrationScript(
//            Commands,
//            Players,
//            Users,
//            Events,
//            Clans,
//            Points,
//            PointAggregates,
//            ServerLogs,
//            scriptDirectory = "bot/src/main/resources/db/migration",
//            scriptName = "V8__"
//        )
//    }

    val us = UserService(db)
    val es = EventService(db)
    val sls = ServerLogService(db)
    val cs = ClanService(db)
    val ps = PlayerService(db)
    val comService = CommandService(db)
    val pointService = PointService(db)

    val modules = module {
        single { jimBot }
        single {
            KlashAPI(
                token = dotenv["CLASH_API_TOKEN"] ?: throw Exception("CLASH_API_TOKEN not found in .env"),
                logger = LoggerFactory.getLogger("com.jimmy.klash"),
            )
        }
        single { db }
        single { us }
        single { es }
        single { sls }
        single { cs }
        single { ps }
        single { comService }
        single { pointService }
    }

    startKoin {
        printLogger()
        modules(modules)
    }

    JimbotStorage.initialize(dotenv["PRODUCTION"].toBoolean())

    initializeJimBotEvents(jimBot)

    DiscordCommandRegistrar.syncGuildCommands(jimBot, Snowflake(JimbotStorage.guildId), dotenv["FORCE_UPDATE_COMMANDS"].toBoolean())

    loadSpotsInfo(jimBot.getGuild(GUILD_ID))

    jimBot.login {
        @OptIn(PrivilegedIntent::class)
        intents += Intent.MessageContent + Intent.GuildMembers + Intent.Guilds + Intent.GuildInvites + Intent.GuildPresences
    }
}

private fun initializeJimBotEvents(jimBot: Kord) {

    CommandRouter.initialize(jimBot)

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

suspend fun ButtonInteractionCreateEvent.processConfirmation(id: ButtonIds.ButtonId, confirmation: Confirmation): Boolean {
    interaction.deferPublicMessageUpdate()
    interaction.message.delete()
    confirmation.getStorageMap().remove(interaction.message.id)
    confirmation.autoCancelJob.cancel()

    if (id.emoji == "✅") {
        confirmation.onConfirm(interaction.channel.asChannel())
    } else if (id.emoji == "❌") {
        confirmation.onDecline(interaction.channel.asChannel())
    }

    return true
}

suspend fun AutoCompleteInteractionCreateEvent.handleAutoCompleteArguments() {
    val log = logger()
    val focusedOption = (interaction.command as? SubCommand)?.options?.entries?.firstOrNull { it.value.focused }?.toPair()
        ?: interaction.command.options.entries.firstOrNull { it.value.focused }?.toPair()
    val argument = focusedOption?.let { Enum.valueOfOrNull<ArgumentType>(it.first) }

    val sub = (interaction.command as SubCommand).name.lowercase()
    val key = "${interaction.command.rootName.lowercase()}:${sub.lowercase()}"
    val module = CommandRouter.modules[key] ?: run{
        log.error("No module found for $key")
        return
    }
    when (argument) {
        ArgumentType.Clan -> {
            interaction.suggestString {
                JimbotStorage.clansList.forEach { (val name1 = name, val tag) ->
                    choice(name1, tag)
                }
            }
        }
        ArgumentType.SubCommand -> {
            val userInput = interaction.focusedOption.value
            val matches = CommandRouter.modules.values
                .filter { it.name.startsWith(userInput, ignoreCase = true) }
                .take(25)
                .sortedBy { it.name }.toMutableList()

            if (matches.size < 25) {
                matches += CommandRouter.modules.values.filterNot { it in matches }
                    .filter { it.name.contains(userInput, ignoreCase = true) }
                    .take(25 - matches.size)
                    .sortedBy { it.name }
            }

            interaction.suggestString {
                matches.forEach { cmd ->
                    choice(cmd.name, cmd.name)
                }
            }
        }
        ArgumentType.Player if module is WarWeight -> {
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
                dbUser.players.forEach { (val id, val name1 = name) ->
                    choice("$name1 ~ $id", id)
                }
            }
        }
        ArgumentType.Player -> {
            val ps by inject<PlayerService>(PlayerService::class.java)
            val value = focusedOption.second.value as String
            ps.getPlayersWithMatching(value).takeIf { it.isNotEmpty() }?.let{
                interaction.suggestString {
                    it.take(25).forEach { [id, name] ->
                        choice("$name ~ $id", id)
                    }
                }
            }
        }
        else -> log.info("$key is not valid command for autocomplete")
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
