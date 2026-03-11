package com.jimmy.commands.leadership

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.hierarchyUpdate

class HierarchyCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = Hierarchy
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Bool, name = "demote"))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val mem = interaction.command.members[ArgumentType.User.n] ?: return
            val demote = interaction.command.booleans["demote"] ?: false

            hierarchyUpdate(mem, "Leadership", !demote)
        }
    }
}