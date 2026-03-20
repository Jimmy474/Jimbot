package com.jimmy.commands.player

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.updateMemberRoleGroup
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class THUpdate : BasePlayerCommand() {

    override val description: String = "Assigns TH Role 1 Higher Or Lower Than Their Currently Assigned Th Role."
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Bool, name = "down"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val mem = interaction.command.members[ArgumentType.User.n] ?: return
            val down = interaction.command.booleans["down"] ?: false

            val roles = JimbotStorage.roleGroupMap["TH"]!!.roles
            val current = roles.firstOrNull { it.sf in mem.roleIds }

            current?.let {
                val newRoleAlias = "th${current.name.removePrefix("TH").toInt() + (if (down) -1 else 1)}"
                val newRole = roles.firstOrNull { it -> it.aliases.any { it == newRoleAlias } }
                newRole?.let {
                    updateMemberRoleGroup(mem, newRoleAlias, "TH")
                    interaction.respondPublic {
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
                interaction.respondPublic {
                    embed {
                        title = "No Town Hall Role Found"
                        color = Color(0xEB4934)
                        description = "${mem.mention} Can't Go Below Town Hall TH13 Or Above TH18."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            }
            interaction.respondPublic {
                embed {
                    title = "No Town Hall Role Found"
                    color = Color(0xEB4934)
                    description =
                        "${mem.mention} Doesn't Have Any Town Hall Role. Either They Are Below Town Hall 13 Or Haven't Been Approved Yet."
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}
