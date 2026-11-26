package com.jimmy.commands.help

import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.CommandType
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.valueOfOrNull
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class ListGroupCommands : BaseHelpCommand() {
    override val description: String = "Lists All Sub Commands For A Specific Command"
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

context(_: GuildChatInputCommandInteractionCreateEvent)
fun MessageBuilder.groupCommandsListEmbed(cmd: CommandType) {
    val byRoot = CommandRouter.modules.filter { it.value.root == cmd }

    embed {
        title = "📘 Jimbot $cmd Commands"
        description = cmd.description
        color = Color(0x478500)
        byRoot.forEach { [_, command] ->
            field {
                name = "`${command.command}`"
                value = command.description
            }
        }
        timestamp = Clock.System.now()
        authorFooter()
    }
}