package com.jimmy.commands.player

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext

class THDownCommand : BasePlayerCommand() {
    override val sub: SubCommandType = THDown
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleThUpDownCommand(false)
        }
    }
}
