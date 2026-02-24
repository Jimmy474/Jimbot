package com.jimmy.commands.leadership

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext

class UnGatekeeperCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = UnGatekeeper
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleGatekeeperCommand(false)
        }
    }
}