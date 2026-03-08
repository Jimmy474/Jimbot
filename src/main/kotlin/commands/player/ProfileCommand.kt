package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.UserService
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class ProfileCommand : BasePlayerCommand() {
    override val sub: SubCommandType = Profile
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User))
    override val allowedRoles: Set<Snowflake> = emptySet()

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val us by inject<UserService>(UserService::class.java)
            val cApi by inject<ClashAPI>(ClashAPI::class.java)

            val member = interaction.command.members[ArgumentType.User.n] ?: interaction.user
            val dbUser = us.getUserById(member.id.value)
            dbUser?.let {
                interaction.respondPublic {
                    embed {
                        title =
                            "${emojiMap["memberhex"]} ${member.nickname ?: member.username}'s Profile ${emojiMap["memberhex"]}"
                        color = Color(0x850322)
                        member.avatar?.cdnUrl?.toUrl()?.let { thumbnail { url = it } }
                        field {
                            inline = true
                            name = "${emojiMap["bullet"]} **Top Role**"
                            value = "${emojiMap["arrowb"]} ${getTopRole(member)}"
                        }
                        field {
                            inline = true
                            name = "${emojiMap["bullet"]} **Username**"
                            value = "${emojiMap["arrowb"]} ${member.username}"
                        }
                        field {
                            inline = true
                            name = "${emojiMap["bullet"]} **User Id**"
                            value = "${emojiMap["arrowb"]} ${member.id.value}"
                        }
                        field {
                            inline = true
                            name = "${emojiMap["bullet"]} **Joined Server**"
                            value =
                                emojiMap["arrowb"].toString() + (member.memberData.joinedAt?.epochSeconds?.let { "<t:$it:f>" }
                                    ?: "Unknown")
                        }
                        field {
                            inline = true
                            name = "${emojiMap["bullet"]} **Joined Discord**"
                            value = "${emojiMap["arrowb"]} <t:${getAccountCreationTimestamp(member.id)}:f>"
                        }
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                    dbUser.players.forEachIndexed { i, it ->
                        val player = cApi.getPlayer(it.id)
                        embed {
                            title =
                                "**${i + 1}.** ${emojiMap["th${player.townHallLevel}"]} ${player.name} ~ ${player.tag}"
                            url = getCocPlayerLink(player.tag)
                            color = Color(0x470422)
                            player.league?.iconUrls?.medium?.let { thumbnail { url = it } }
                            field {
                                inline = true
                                name = "${emojiMap["bullet"]} **Clan**"
                                value = "${emojiMap["arrowb"]} ${getClanNameTagWithLink(player.clan)}"
                            }
                            field {
                                inline = true
                                name = "${emojiMap["bullet"]} **Role**"
                                value = emojiMap["arrowb"].toString() + (player.role?.name ?: "Not In Clan")
                            }
                            field {
                                inline = true
                                name = "${emojiMap["bullet"]} **CC**"
                                value = "${emojiMap["arrowb"]} ${getChocolateTagWithLink(player.tag, "Link")}"
                            }
                            field {
                                name = "${emojiMap["bullet"]} **Stats**"
                                value = "${emojiMap["arrowb"]} ${emojiMap["fullstar"]} : ${player.warStars}, " +
                                        "${emojiMap["xp"]} : ${player.expLevel}, " +
                                        "${emojiMap["cocfight"]} : ${player.attackWins}, " +
                                        "${emojiMap["cocshield"]} : ${player.defenseWins}"
                            }
                            timestamp = Clock.System.now()
                            authorFooter()
                        }
                    }
                }
            }
        }
    }
}
