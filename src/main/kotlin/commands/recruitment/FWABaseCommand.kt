package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic

class FWABaseCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = FWABase
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.TownHallFullRange))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val th = interaction.command.integers[ArgumentType.TownHallFullRange.n] ?: -1
            interaction.respondPublic {
                if (th == -1L) JimbotStorage.thRangeFull.forEach { thLinkEmbed(it.toLong()) } else thLinkEmbed(th)
            }
        }
    }
}