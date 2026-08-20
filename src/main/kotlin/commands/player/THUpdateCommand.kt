package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class THUpdateCommand : BasePlayerCommand() {
    override val sub: SubCommandType = THUpdate
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Bool, name = "down"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val mem = interaction.command.members[ArgumentType.User.n] ?: return
            val down = interaction.command.booleans["down"] ?: false

            val roles = JimbotStorage.roleGroupMap["TH"]!!.roles
            val current = roles.firstOrNull { it.sf in mem.roleIds }

            current?.let {
                val newRoleAlias = "th${current.name.removePrefix("TH").toInt() + (if (down) -1 else 1)}"
                val newRole = roles.firstOrNull { it -> it.aliases.any { it == newRoleAlias } }
                newRole?.let {
                    updateMemberRoleGroup(mem, newRoleAlias, "TH")
                    response.respond {
                        embed {
                            title = "Town Hall Role Updated"
                            color = Color(0xB4EB34)
                            description = "Town Hall Role Updated For ${mem.mention}, New Role Is <@&${it.id}>"
                            timestamp = Clock.System.now()
                            authorFooter()
                        }
                    }
                    return
                }
                response.respond {
                    embed {
                        title = "No Town Hall Role Found"
                        color = Color(0xEB4934)
                        description = "${mem.mention} Can't go below TH${JimbotStorage.thRange.first} or above TH${JimbotStorage.thRange.last}."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            }
            response.respond {
                embed {
                    title = "No Town Hall Role Found"
                    color = Color(0xEB4934)
                    description =
                        "${mem.mention} Doesn't Have Any Town Hall Role. Either they are outside the configured Town Hall range or haven't been approved yet."
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}
