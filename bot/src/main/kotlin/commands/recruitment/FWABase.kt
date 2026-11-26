package com.jimmy.commands.recruitment

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.thLinkEmbed
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.behavior.interaction.response.respond

@SlashCommand
class FWABase : BaseRecruitmentCommand() {
    override val description: String = "Send An FWA Base Link For The Given Town Hall Level."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.TownHallFullRange))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val th = interaction.command.integers[ArgumentType.TownHallFullRange.n] ?: -1
            val chunks = if (th == -1L) JimbotStorage.thRangeFull.chunked(10) else listOf(listOf(th.toInt()))
            val resp = interaction.deferPublicResponse()
            val response = resp.respond {
                chunks.first().forEach { thLinkEmbed(it.toLong()) }
            }
            chunks.drop(1).forEach { ths -> response.createPublicFollowup { ths.forEach { thLinkEmbed(it.toLong()) } } }
        }
    }
}
