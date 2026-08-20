package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.core.behavior.interaction.response.respond
import org.koin.java.KoinJavaComponent.inject

class LinkCommand : BasePlayerCommand() {
    override val sub: SubCommandType = Link
    override val arguments: List<Argument> = listOf(
        Argument(User, false),
        Argument(PlayerTag, false),
        Argument(Bool, name = "unlink")
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferEphemeralResponse()
            val user = interaction.command.users[ArgumentType.User.n] ?: return
            val playerTag = interaction.command.strings[ArgumentType.PlayerTag.n]?.withPrefix("#") ?: return
            val unlink = interaction.command.booleans["unlink"] ?: false

            val us by inject<UserService>(UserService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)
            val cs by inject<ClashAPI>(ClashAPI::class.java)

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
                val clashPlayer = cs.getPlayer(playerTag)
                val clan = JimbotStorage.clansList.firstOrNull {
                    it.tag.equals(
                        clashPlayer.clan?.tag?.withPrefix("#"),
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
                val _ = ps.addPlayer(playerTag, clashPlayer.name, dbUser.id, clan?.id)
                response.respond { content = "Player Account Linked With The User ${user.mention}" }
            }
            manageNickname(user.asMember(interaction.guildId))
        }
    }
}