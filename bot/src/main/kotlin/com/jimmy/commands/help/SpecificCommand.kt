package com.jimmy.commands.help

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.commands.CommandRouter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.CommandService
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import generated.GeneratedCommands
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class SpecificCommand : BaseHelpCommand() {
    override val description: String = "Detailed Info Of A Specific Sub Command"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.SubCommand, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val selected = interaction.command.strings[ArgumentType.SubCommand.n] ?: return

            val sCmd = CommandRouter.modules.values.firstOrNull { it.name.equals(selected, ignoreCase = true) } ?: throw JimbotException.CommandNotFound()

            val descriptor = GeneratedCommands.descriptorsByKey.values.firstOrNull { (val key, val sub) ->
                sub.equals(selected, ignoreCase = true) || key.equals(selected, ignoreCase = true)
            }
            val cs by inject<CommandService>(CommandService::class.java)
            val cmd = cs.getCommand(sCmd.key) ?: throw JimbotException.CommandNotFound("Command Not Found In DB")

            interaction.respondPublic {
                embed {
                    title = "📘 Help: <${sCmd.command}:${cmd.commandId}>"
                    color = Color(0x478500)
                    description = sCmd.description

                    field {
                        name = "**Syntax**"
                        value = "`${sCmd.syntax}`"
                        inline = false
                    }

                    if (descriptor != null && descriptor.category.isNotBlank()) {
                        field {
                            name = "**Category**"
                            value = descriptor.category
                            inline = true
                        }
                    }

                    if (descriptor != null && descriptor.cooldownSeconds > 0L) {
                        field {
                            name = "**Cooldown**"
                            value = "${descriptor.cooldownSeconds}s (${descriptor.cooldownType})"
                            inline = true
                        }
                    }

                    if (sCmd.arguments.isNotEmpty()) {
                        sCmd.arguments.forEach { (val argType = type, val optional, val name1 = name) ->
                            field {
                                name = "**$name1** (${if (optional) "Optional" else "Required"})"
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
