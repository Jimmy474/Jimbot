package com.jimmy.commands.leadership

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.hierarchyUpdate
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent

class PromoteCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = Promote
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleProDeCommand()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleProDeCommand(promote: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    hierarchyUpdate(mem, "Leadership", promote)
}
