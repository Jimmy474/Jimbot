package com.jimmy.commands.leadership

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class GatekeeperCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = Gatekeeper
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleGatekeeperCommand()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleGatekeeperCommand(add: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    val rec = rolesList.firstOrNull { it.aliases.contains("recLns") } ?: return
    val gate = rolesList.firstOrNull { it.aliases.contains("gate") } ?: return

    addRmRoles(add, mem, Snowflake(rec.id), Snowflake(gate.id))
    interaction.respondPublic {
        embed {
            title = "Gatekeeper"
            description = "${mem.mention} Is ${if (!add) "No Longer" else "Now"} A Gatekeeper."
            color = if (!add) Color(0xFF0000) else Color(0x00FF00)
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}
