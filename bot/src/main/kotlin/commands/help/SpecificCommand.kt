package com.jimmy.commands.help

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class SpecificCommand : BaseHelpCommand() {
    override val description: String = "Detailed Info Of A Specific Sub Command"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.SubCommand, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {

            val selected = interaction.command.strings[ArgumentType.SubCommand.n] ?: return

            val sCmd = CommandRouter.modules.firstOrNull { it.name.equals(selected, ignoreCase = true) } ?: run {
                interaction.respondPublic { content = "Command Not Found" }
                return
            }

            interaction.respondPublic {
                embed {
                    title = "📘 Help: `${sCmd.command}`"
                    color = Color(0x478500)
                    description = sCmd.description

                    field {
                        name = "**Syntax**"
                        value = "`${sCmd.syntax}`"
                        inline = false
                    }

                    if (sCmd.arguments.isNotEmpty()) {
                        sCmd.arguments.forEach { arg ->
                            val argType = arg.type
                            field {
                                name = "**${arg.name}** (${if (arg.optional) "Optional" else "Required"})"
                                value = """
                                    ${JimbotStorage.emojiMap["bullet"]} **Type :** `${argType.name}`
                                    ${JimbotStorage.emojiMap["bullet"]} **Description :** ${argType.description}
                                    ${JimbotStorage.emojiMap["bullet"]} **Example :** `${
                                    argType.exs().joinToString("`, `")
                                }`
                                """.trimIndent()
                                inline = false
                            }
                        }
                    }

                    field {
                        name = "${JimbotStorage.emojiMap["info"]} Notes"
                        value = """
                            ${JimbotStorage.emojiMap["bullet"]} Parameters Marked With `[ ]` Are Optional.
                            ${JimbotStorage.emojiMap["bullet"]} Examples Are Provided For Valid Inputs.
                        """.trimIndent()
                    }

                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}