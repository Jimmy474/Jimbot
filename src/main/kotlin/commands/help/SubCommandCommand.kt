package com.jimmy.commands.help

import com.jimmy.*
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class SubCommandCommand : BaseHelpCommand() {
    override val sub: SubCommandType = SubCommand
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.SubCommand, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val commandRouter by inject<CommandRouter>(CommandRouter::class.java)

            val selected =
                interaction.command.strings[ArgumentType.SubCommand.n]?.split(" ")?.map { it.trim() } ?: return
            val root = Enum.valueOfOrNull<CommandType>(selected[0]) ?: run {
                interaction.respondPublic { content = "Command Type Not Found" }
                return
            }

            val sub = Enum.valueOfOrNull<SubCommandType>(selected[1]) ?: run {
                interaction.respondPublic { content = "SubCommand Type Not Found" }
                return
            }

            val sCmd = commandRouter.modules.firstOrNull { it.root == root && it.sub == sub } ?: run {
                interaction.respondPublic { content = "Command Not Found" }
                return
            }

            interaction.respondPublic {
                embed {
                    title = "📘 Help: `${sCmd.getCommand()}`"
                    color = Color(0x478500)
                    description = sCmd.getDescription()

                    field {
                        name = "**Syntax**"
                        value = "`${sCmd.getSyntax()}`"
                        inline = false
                    }

                    if (sCmd.arguments.isNotEmpty()) {
                        sCmd.arguments.forEach { arg ->
                            val argType = arg.type
                            field {
                                name = "**${arg.name}** (${if (arg.optional) "Optional" else "Required"})"
                                value = """
                                    ${emojiMap["bullet"]} Type: `${argType.name}`
                                    ${emojiMap["bullet"]} Description: ${argType.description}
                                    ${emojiMap["bullet"]} Example: `${argType.exs.joinToString("`, `")}`
                                """.trimIndent()
                                inline = false
                            }
                        }
                    }

                    field {
                        name = "${emojiMap["info"]} Notes"
                        value = """
                            ${emojiMap["bullet"]} Parameters Marked With `[ ]` Are Optional.
                            ${emojiMap["bullet"]} Examples Are Provided For Valid Inputs.
                        """.trimIndent()
                    }

                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}