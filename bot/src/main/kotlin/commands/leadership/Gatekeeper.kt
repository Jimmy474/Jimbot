package com.jimmy.commands.leadership

import com.jimmy.addRmRoles
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.roleAliasMap
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Gatekeeper : BaseLeadershipCommand() {
    override val description: String = "Assigns Or Removes The Gatekeeper Role From The User."
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Bool, name = "remove"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val mem = interaction.command.members[ArgumentType.User.n] ?: return
            val remove = interaction.command.booleans["remove"] ?: false

            val rec = roleAliasMap["recLns"] ?: return
            val gate = roleAliasMap["gate"] ?: return

            addRmRoles(!remove, mem, Snowflake(rec.id), Snowflake(gate.id))
            response.respond {
                embed {
                    title = "Gatekeeper"
                    description = "${mem.mention} Is ${if (remove) "No Longer" else "Now"} A Gatekeeper."
                    color = if (remove) Color(0xFF0000) else Color(0x00FF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}
