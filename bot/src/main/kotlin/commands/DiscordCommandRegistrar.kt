package com.jimmy.commands

import com.jimmy.JimbotStorage
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.CommandType
import com.jimmy.database.CommandDTO
import com.jimmy.database.CommandService
import dev.kord.common.entity.ChannelType
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.entity.application.GuildChatInputCommand
import dev.kord.rest.builder.interaction.*
import generated.GeneratedCommands
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.koin.java.KoinJavaComponent.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.security.MessageDigest

object DiscordCommandRegistrar {

    private val logger: Logger = LoggerFactory.getLogger(DiscordCommandRegistrar::class.java)

    suspend fun syncGuildCommands(jimBot: Kord, guildId: Snowflake, force: Boolean = false) {
        val cs by inject<CommandService>(CommandService::class.java)
        val _ = cs.removeOldCommands(GeneratedCommands.bySlashName.keys.toList())
        val grouped = GeneratedCommands.bySlashName.values.groupBy { it.root }
        [val hashCheck, val updatedCommands] = computeCommandsHash()

        if (!force && hashCheck) {
            logger.info("Guild commands unchanged; skipping Discord API sync.")
            return
        }

        try {
            val commands = jimBot.createGuildApplicationCommands(guildId) {
                grouped.forEach { [rootCmd, subCommands] ->
                    input(name = rootCmd.n, description = rootCmd.description) {
                        subCommands.forEach { sub ->
                            subCommand(name = sub.name, description = sub.description) {
                                sub.arguments.forEach { arg ->
                                    processArgument(this, arg)
                                }
                            }
                        }
                    }
                    logger.info("Prepared command group: {} ({} subcommands)", rootCmd.n, subCommands.size)
                }
            }
            commands.collect { command ->
                if(command is GuildChatInputCommand){
                    command.subCommands.keys.map { s -> "${command.name}:$s" }.forEach {
                        key -> cs.updateCommand(CommandDTO(key, updatedCommands[key]!!, command.id.value))
                    }
                }
            }

            logger.info("All guild commands synchronized successfully")
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            logger.error("Failed to bulk sync guild commands: {}", e.message, e)
        }
    }

    private suspend fun computeCommandsHash(): Pair<Boolean, MutableMap<String, ByteArray>> {
        val cs by inject<CommandService>(CommandService::class.java)
        var hashCheck = true
        val updatedCommands: MutableMap<String, ByteArray> = mutableMapOf()

        GeneratedCommands.bySlashName.forEach { [key,value] ->
            val signature = buildString {
                append("SUB:${value.name}|${value.description}\n")
                value.arguments.forEach { (val type, val optional, val name) ->
                    append("  ARG:$name|${type.name}|${type.description}|$optional|${getChoicesSignature(type)}\n")
                }
            }
            val hash: ByteArray = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray(Charsets.UTF_8))
            if(!cs.validateHash(key, hash)) hashCheck = false
            updatedCommands[key] = hash
        }

        return hashCheck to updatedCommands
    }

    private fun getChoicesSignature(type: ArgumentType): String = when (type) {
        ArgumentType.Clan -> JimbotStorage.clansList.joinToString(",") { (val name, val tag) -> "$name:$tag" }
        ArgumentType.TownHall -> JimbotStorage.thRange.joinToString(",")
        ArgumentType.TownHallFullRange -> JimbotStorage.thRangeFull.joinToString(",")
        ArgumentType.Command -> CommandType.entries.joinToString(",") { it.name }
        else -> ""
    }

    fun processArgument(builder: SubCommandBuilder, arg: Argument) {
        when (arg.type) {
            ArgumentType.User -> builder.user(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.Role -> builder.role(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.Timestamp, ArgumentType.Integer -> builder.integer(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.Date -> builder.string(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.Float -> builder.number(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.TownHall -> builder.integer(arg.name, arg.type.description) {
                required = !arg.optional
                JimbotStorage.thRange.forEach {
                    choice("TH$it", it.toLong())
                }
            }
            ArgumentType.TownHallFullRange -> builder.integer(arg.name, arg.type.description) {
                required = !arg.optional
                JimbotStorage.thRangeFull.forEach {
                    choice("TH$it", it.toLong())
                }
            }
            ArgumentType.Command -> builder.string(arg.name, arg.type.description) {
                required = !arg.optional
                CommandType.entries.forEach {
                    choice(it.name, it.name)
                }
            }
            ArgumentType.Bool -> builder.boolean(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.Count -> builder.integer(arg.name, arg.type.description) {
                required = !arg.optional
                (1L..5L).forEach {
                    choice("$it", it)
                }
            }
            ArgumentType.PlayerTag, ArgumentType.String, ArgumentType.ClanTag -> builder.string(arg.name, arg.type.description) {
                required = !arg.optional
            }
            ArgumentType.SubCommand, ArgumentType.Player, ArgumentType.Clan -> builder.string(arg.name, arg.type.description) {
                required = !arg.optional
                autocomplete = true
            }
            ArgumentType.Color -> builder.string(arg.name, arg.type.description) {
                minLength = 7
                maxLength = 7
                required = !arg.optional
            }
            ArgumentType.Channel -> builder.channel(arg.name, arg.type.description) {
                required = !arg.optional
                channelTypes = listOf(ChannelType.GuildText, ChannelType.GuildVoice)
            }
            ArgumentType.Category -> builder.channel(arg.name, arg.type.description) {
                required = !arg.optional
                channelTypes = listOf(ChannelType.GuildCategory)
            }
            ArgumentType.Enum -> builder.string(arg.name, arg.type.description) {
                required = !arg.optional
                arg.options?.forEach { [name, value] ->
                    choice(name, value)
                }
            }
        }
    }
}