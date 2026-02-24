package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class THUpCommand : BasePlayerCommand() {
    override val sub: SubCommandType = THUp
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleThUpDownCommand()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleThUpDownCommand(up: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    val roles = roleGroups.first { it.name == "TH" }.roles
    val current = roles.firstOrNull { Snowflake(it.id) in mem.roleIds }

    current?.let {
        val newRoleAlias = "th${current.name.removePrefix("TH").toInt() + (if (up) 1 else -1)}"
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
