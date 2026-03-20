package com.jimmy.commands.player

import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.jimmy.withPrefix
import dev.kord.core.behavior.interaction.respondEphemeral
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
class WarWeight : BasePlayerCommand() {

    override val description: String = "Lets You Edit War Weights Of Users."
    override val arguments: List<Argument> = listOf(
        Argument(User, false),
        Argument(Player, false),
        Argument(ArgumentType.Integer, false)
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.users[ArgumentType.User.n] ?: return
            val playerTag = interaction.command.strings[ArgumentType.Player.n]?.withPrefix("#") ?: return
            val weight = interaction.command.integers[ArgumentType.Integer.n]?.toInt() ?: return

            val us by inject<UserService>(UserService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)

            val dbUser = us.getUserById(user.id.value) ?: run {
                interaction.respondEphemeral {
                    content = "User Not Found"
                }; return
            }
            if (dbUser.players.none { it.id == playerTag }) {
                interaction.respondEphemeral {
                    content =
                        "Player Account Not Linked With The User ${user.mention}, Use The `/player link` Command To Link That Account First."
                }; return
            }

            if (ps.updateWarWeight(playerTag, weight)) {
                interaction.respondEphemeral { content = "War Weight Updated" }
            } else {
                interaction.respondEphemeral { content = "Failed To Update War Weight" }
            }

        }
    }
}

