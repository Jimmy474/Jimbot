package com.jimmy.commands.help

import com.jimmy.*
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class ListGroupCommandsCommand : BaseHelpCommand() {
    override val sub: SubCommandType = ListGroupsCommands
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Command, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val cmdString = interaction.command.strings[ArgumentType.Command.n]!!
            val cmd = Enum.valueOfOrNull<CommandType>(cmdString) ?: run {
                interaction.respondEphemeral { content = "Command Not Found" }
                return
            }
            interaction.respondPublic {
                groupCommandsListEmbed(cmd)
            }
        }
    }
}

context(mb: MessageBuilder, evt: GuildChatInputCommandInteractionCreateEvent)
fun groupCommandsListEmbed(cmd: CommandType) {
    val commandRouter by inject<CommandRouter>(CommandRouter::class.java)
    val byRoot = commandRouter.modules.filter { it.root == cmd }

    mb.embed {
        title = "📘 Jimbot $cmd Commands"
        description = cmd.description
        color = Color(0x478500)
        byRoot.forEach { command ->
            field {
                name = "`${command.getCommand()}`"
                value = command.getDescription()
            }
        }
        timestamp = Clock.System.now()
        authorFooter()
    }
}