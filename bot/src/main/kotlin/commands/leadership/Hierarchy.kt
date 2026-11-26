package com.jimmy.commands.leadership

import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.hierarchyUpdate
import dev.kord.core.behavior.interaction.response.respond

@SlashCommand
class Hierarchy : BaseLeadershipCommand() {
    override val description: String = "Promote Or Demotes A User In Leadership Hierarchy."
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Bool, name = "demote"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferEphemeralResponse()
            val mem = interaction.command.members[ArgumentType.User.n] ?: return
            val demote = interaction.command.booleans["demote"] ?: false

            hierarchyUpdate(mem, "Leadership", !demote)
            response.respond { content = "Hierarchy Updated" }
        }
    }
}

