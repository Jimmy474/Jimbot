package com.jimmy.commands.player

import com.jimmy.Argument
import com.jimmy.ArgumentType
import com.jimmy.SubCommandType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.jimmy.withPrefix
import dev.kord.core.behavior.interaction.response.respond
import org.koin.java.KoinJavaComponent.inject

class WarWeightCommand : BasePlayerCommand() {
    override val sub: SubCommandType = WarWeight
    override val arguments: List<Argument> = listOf(
        Argument(User, false),
        Argument(Player, false),
        Argument(ArgumentType.Integer, false)
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferEphemeralResponse()
            val user = interaction.command.users[ArgumentType.User.n] ?: return
            val playerTag = interaction.command.strings[ArgumentType.Player.n]?.withPrefix("#") ?: return
            val weight = interaction.command.integers[ArgumentType.Integer.n]?.toInt() ?: return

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

