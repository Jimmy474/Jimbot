package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.UserService
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class Profile : BasePlayerCommand() {

    override val description: String = "Shows The Profile For A User."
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
                            "${JimbotStorage.emojiMap["memberhex"]} ${member.nickname ?: member.username}'s Profile ${JimbotStorage.emojiMap["memberhex"]}"
                        color = Color(0x850322)
                        member.avatar?.cdnUrl?.toUrl()?.let { thumbnail { url = it } }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Top Role**"
                            value = "${JimbotStorage.emojiMap["arrowb"]} ${getTopRole(member)}"
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Username**"
                            value = "${JimbotStorage.emojiMap["arrowb"]} ${member.username}"
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **User Id**"
                            value = "${JimbotStorage.emojiMap["arrowb"]} ${member.id.value}"
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Joined Server**"
                            value =
                                JimbotStorage.emojiMap["arrowb"].toString() + (member.memberData.joinedAt?.epochSeconds?.let { "<t:$it:f>" }
                                    ?: "Unknown")
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Joined Discord**"
                            value =
                                "${JimbotStorage.emojiMap["arrowb"]} <t:${getAccountCreationTimestamp(member.id)}:f>"
                        }
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                    dbUser.players.forEachIndexed { i, it ->
                        val player = cApi.getPlayer(it.id)
                        embed {
                            title =
                                "**${i + 1}.** ${JimbotStorage.emojiMap["th${player.townHallLevel}"]} ${player.name} ~ ${player.tag}"
                            url = getCocPlayerLink(player.tag)
                            color = Color(0x470422)
                            player.league?.iconUrls?.medium?.let { thumbnail { url = it } }
                            field {
                                inline = true
                                name = "${JimbotStorage.emojiMap["bullet"]} **Clan**"
                                value = "${JimbotStorage.emojiMap["arrowb"]} ${getClanNameTagWithLink(player.clan)}"
                            }
                            field {
                                inline = true
                                name = "${JimbotStorage.emojiMap["bullet"]} **Role**"
                                value =
                                    JimbotStorage.emojiMap["arrowb"].toString() + (player.role?.name ?: "Not In Clan")
                            }
                            field {
                                inline = true
                                name = "${JimbotStorage.emojiMap["bullet"]} **CC**"
                                value =
                                    "${JimbotStorage.emojiMap["arrowb"]} ${getChocolateTagWithLink(player.tag, "Link")}"
                            }
                            field {
                                name = "${JimbotStorage.emojiMap["bullet"]} **Stats**"
                                value =
                                    "${JimbotStorage.emojiMap["arrowb"]} ${JimbotStorage.emojiMap["fullstar"]} : ${player.warStars}, " +
                                            "${JimbotStorage.emojiMap["xp"]} : ${player.expLevel}, " +
                                            "${JimbotStorage.emojiMap["cocfight"]} : ${player.attackWins}, " +
                                            "${JimbotStorage.emojiMap["cocshield"]} : ${player.defenseWins}"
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
