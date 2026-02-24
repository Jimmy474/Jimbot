package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class M1Command : BasePlayerCommand() {
    override val sub: SubCommandType = M1
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.User, false),
        Argument(ArgumentType.Bool, name = "remove")
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.members[ArgumentType.User.n] ?: run {
                interaction.respondEphemeral {
                    content = "not in members"
                }
                return
            }
            val remove = interaction.command.booleans["remove"] == true

            if (!remove) {
                user.addRole(Snowflake(roleAliasMap["cwlLns"]!!.id))
                user.addRole(Snowflake(roleAliasMap["m1"]!!.id))

                interaction.respondPublic {
                    embed {
                        title = "${emojiMap["greentick"]} Promoted To M1 CWL"
                        color = Color(0x7EFF61)
                        description = "${user.mention} Is Now An M1 Player And Will Participate In M1 CWL Clan."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            } else {
                user.removeRole(Snowflake(roleAliasMap["cwlLns"]!!.id))
                user.removeRole(Snowflake(roleAliasMap["m1"]!!.id))

                interaction.respondPublic {
                    embed {
                        title = "${emojiMap["redcross"]} Demoted From M1 CWL"
                        color = Color(0xFF6161)
                        description =
                            "${user.mention} Is No Longer An M1 Player And Will Not Participate In M1 CWL Clan."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }
}