package com.jimmy.commands.sync

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext

class UnRepCommand : BaseSyncCommand() {
    override val sub: SubCommandType = UnRep
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.User, false),
//        Argument(ArgumentType.Clan, false),
        //TODO: Add Ability to remove from a specific clan
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleRepCommand(false)
        }
    }
}