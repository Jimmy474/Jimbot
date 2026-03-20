package com.jimmy.commands.recruitment

import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getRandomColor
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Hello : BaseRecruitmentCommand() {

    override val description: String = "Says Hello"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.members[ArgumentType.User.n]
            val author = interaction.user
            interaction.respondPublic {
                embed {
                    title = "Hello !"
                    color = getRandomColor()
                    description =
                        "${author.mention}${if (user != null && user.id != author.id) " Is Saying Hello To You, ${user.mention}" else ""}"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}