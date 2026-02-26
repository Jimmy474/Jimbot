package com.jimmy.commands.leadership

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class RsRoleCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = RsRole
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val mem = interaction.command.members[ArgumentType.User.n] ?: return

            mem.roleIds.forEach { id ->
                mem.removeRole(id)
            }
            manageNickname(mem)
            interaction.respondPublic {
                embed {
                    title = "Reset Roles"
                    color = Color(0x478500)
                    description = "All Roles Removed From ${mem.mention}"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}
