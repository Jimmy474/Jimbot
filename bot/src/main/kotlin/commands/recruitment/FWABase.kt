package com.jimmy.commands.recruitment

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.create.InteractionResponseCreateBuilder
import dev.kord.rest.builder.message.embed
import java.nio.file.Path
import kotlin.io.path.exists

@SlashCommand
class FWABase : BaseRecruitmentCommand() {

    override val description: String = "Send An FWA Base Link For The Given Town Hall Level."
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
        val addImage = Path.of("./resources/images/th$th.png").let {
            if (it.exists()) {
                addFile(it)
                true
            } else false
        }
        embed {
            title = "FWA Base Link For Town Hall $th"
            color = JimbotStorage.spots.first { it.th.toLong() == th }.color
            description = JimbotStorage.data.fwaBases["th$th"] ?: "No FWA Base Found"
            if (addImage) image = "attachment://th$th.png"
        }
    }
}