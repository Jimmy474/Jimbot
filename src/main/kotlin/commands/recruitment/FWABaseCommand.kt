package com.jimmy.commands.recruitment

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.create.InteractionResponseCreateBuilder
import dev.kord.rest.builder.message.embed
import java.nio.file.Path

class FWABaseCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = FWABase
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.TownHall))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val th = interaction.command.integers[ArgumentType.TownHall.n] ?: -1
            interaction.respondPublic {
                if (th == -1L) (13L..18L).forEach { thLinkEmbed(it) } else thLinkEmbed(th)
            }
        }
    }

    fun InteractionResponseCreateBuilder.thLinkEmbed(th: Long) {
        addFile(Path.of("src/main/resources/th$th.png"))
        embed {
            title = "FWA Base Link For Town Hall $th"
            color = JimbotStorage.spots.first { it.th.toLong() == th }.color
            description = JimbotStorage.data.fwaBases["th$th"] ?: "No FWA Base Found"
            image = "attachment://th$th.png"
        }
    }
}