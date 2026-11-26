package com.jimmy.commands.leadership

import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.manageNickname
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class RsRole : BaseLeadershipCommand() {
    override val description: String = "Reset All Roles For A User"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val mem = interaction.command.members[ArgumentType.User.n] ?: return

            mem.roleIds.forEach { id ->
                mem.removeRole(id)
            }
            manageNickname(mem)
            response.respond {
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
