package com.jimmy.commands.player

import com.jimmy.*
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PointService
import com.jimmy.database.UserService
import com.jimmy.klash.api.KlashAPI
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
@AutoDefer
class Profile : BasePlayerCommand() {

    override val description: String = "Shows The Profile For A User."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User))
    override val allowedRoles: Set<Snowflake> = emptySet()

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val us by inject<UserService>(UserService::class.java)
            val pointsService by inject<PointService>(PointService::class.java)
            val cApi by inject<KlashAPI>(KlashAPI::class.java)
            val deferred = context.deferredPublic ?: return

            val member = interaction.command.members[ArgumentType.User.n] ?: interaction.user
            val dbUser = us.getUserById(member.id.value) ?: throw JimbotException.UserNotFound()
            val resp = deferred.respond {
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
            }
            dbUser.players.forEachIndexed { i, it ->
                (val tag, val name1 = name, val clan, val role, val expLevel, val townHallLevel, val warStars, val leagueTier, val attackWins, val defenseWins) = cApi.getPlayer(it.id)
                resp.createPublicFollowup {
                    embed {
                        title =
                            "**${i + 1}.** ${JimbotStorage.emojiMap["th$townHallLevel"]} $name1 ~ $tag"
                        url = getCocPlayerLink(tag)
                        color = Color(0x470422)
                        thumbnail { url = leagueTier.iconUrls.large }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Clan**"
                            value = "${JimbotStorage.emojiMap["arrowb"]} ${getClanNameTagWithLink(clan)}"
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **Role**"
                            value =
                                JimbotStorage.emojiMap["arrowb"].toString() + (role?.name ?: "Not In Clan")
                        }
                        field {
                            inline = true
                            name = "${JimbotStorage.emojiMap["bullet"]} **CC**"
                            value =
                                "${JimbotStorage.emojiMap["arrowb"]} ${getChocolateTagWithLink(tag, "Link")}"
                        }
                        field {
                            name = "${JimbotStorage.emojiMap["bullet"]} **Stats**"
                            value =
                                """${JimbotStorage.emojiMap["fullstar"]} : $warStars
                                   ${JimbotStorage.emojiMap["xp"]} : $expLevel
                                   ${JimbotStorage.emojiMap["cocfight"]} : $attackWins
                                   ${JimbotStorage.emojiMap["cocshield"]} : $defenseWins
                                """.trimIndent()
                            inline = true
                        }
                        field {
                            name = "${JimbotStorage.emojiMap["bullet"]} **War Weight**"
                            value = "${JimbotStorage.emojiMap["arrowb"]} ${it.warWeight}"
                            inline = true
                        }
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                    val summary = pointsService.getActivitySummary(it.id)
                    activityEmbed(summary, it)
                }
            }
        }
    }
}
