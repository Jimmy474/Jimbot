package com.jimmy.commands.player

import com.jimmy.JimbotStorage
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
import com.jimmy.klash.api.KlashAPI

@SlashCommand
@AutoDefer(true)
class Link : BasePlayerCommand() {

    override val description: String = "Links Players In Game Account With The Selected User."
    override val arguments: List<Argument> = listOf(
        Argument(User, false),
        Argument(PlayerTag, false),
        Argument(Bool, name = "unlink")
    )

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredEphemeral ?: return
        with(context.event) {
            val user = interaction.command.users[User.n] ?: run {
                response.respond { content = "User is required." }
                return
            }
            val playerTag = interaction.command.strings[PlayerTag.n]?.withPrefix("#") ?: run {
                response.respond { content = "Player tag is required." }
                return
            }
            val unlink = interaction.command.booleans["unlink"] ?: false

            val us by inject<UserService>(UserService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)
            val cs by inject<KlashAPI>(KlashAPI::class.java)

            val dbUser = us.getUserById(user.id.value) ?: run {
                response.respond {
                    content = "User Not Found"
                }; return
            }
            val player = ps.getPlayer(playerTag)

            if (unlink) {
                player?.let {
                    if (it.userId == dbUser.id) {
                        ps.deletePlayer(playerTag)
                        response.respond {
                            content = "Player Account Unlinked From The User ${user.mention}"
                        }
                    } else {
                        response.respond {
                            content =
                                "Player Account Is Linked With A Different User ${it.userMention}, Select The Correct User To Unlink That Account."
                        }
                    }
                    return
                }
                response.respond { content = "Player Account Not Found" }
            } else {
                (val name1 = name, val clan1 = clan) = cs.getPlayer(playerTag)
                val clan = JimbotStorage.clansList.firstOrNull {
                    it.tag.equals(
                        clan1?.tag?.withPrefix("#"),
                        ignoreCase = true
                    )
                }
                player?.let {
                    if (it.userId != dbUser.id) {
                        response.respond {
                            content =
                                "Player Account Is Linked With A Different User ${it.userMention}, Use The `/player link` Command With Unlink Option As True To Unlink That Account First."
                        }
                    } else {
                        response.respond {
                            content = "Player Account Already Linked With The User ${user.mention}"
                        }
                    }
                    return
                }
                val _ = ps.addPlayer(playerTag, name1, dbUser.id, clan?.id)
                response.respond { content = "Player Account Linked With The User ${user.mention}" }
            }
        }
    }
}