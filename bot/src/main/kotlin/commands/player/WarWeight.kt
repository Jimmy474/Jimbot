package com.jimmy.commands.player

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.jimmy.withPrefix
import dev.kord.core.behavior.interaction.response.respond
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer(true)
class WarWeight : BasePlayerCommand() {

    override val description: String = "Lets You Edit War Weights Of Users."
    override val arguments: List<Argument> = listOf(
        Argument(User, false),
        Argument(Player, false),
        Argument(Integer, false)
    )

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredEphemeral ?: return
        with(context.event) {
            val user = interaction.command.users[User.n] ?: run {
                response.respond { content = "User is required." }
                return
            }
            val playerTag = interaction.command.strings[Player.n]?.withPrefix("#") ?: run {
                response.respond { content = "Player tag is required." }
                return
            }
            val weight = interaction.command.integers[Integer.n]?.toInt() ?: run {
                response.respond { content = "War weight is required." }
                return
            }

            val us by inject<UserService>(UserService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)

            val dbUser = us.getUserById(user.id.value) ?: run {
                response.respond {
                    content = "User Not Found"
                }; return
            }
            if (dbUser.players.none { it.id == playerTag }) {
                response.respond {
                    content =
                        "Player Account Not Linked With The User ${user.mention}, Use The `/player link` Command To Link That Account First."
                }; return
            }

            if (ps.updateWarWeight(playerTag, weight)) {
                response.respond { content = "War Weight Updated" }
            } else {
                response.respond { content = "Failed To Update War Weight" }
            }

        }
    }
}

