package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import com.jimmy.getCocClanLink
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class ClanEmbedsCommand : BaseClanCommand() {
    override val sub: SubCommandType = ClanEmbeds

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val cApi by inject<ClashAPI>(ClashAPI::class.java)

            interaction.respondPublic {
                JimbotStorage.clansMap.entries.forEach { entry ->
                    val ci = entry.value
                    val clan = cApi.getClan(ci.tag)
                    embed {
                        title = "${ci.name} ~ ${ci.tag}"
                        url = getCocClanLink(ci.tag)
                        clan.badgeUrls.large?.let { thumbnail { url = it } }
                        color = Color(0x478500)
                        description = JimbotStorage.data.clanEmbed
                            .replace("[1]", "${clan.clanCapital?.capitalHallLevel ?: 0}")
                            .replace(
                                "[2]",
                                clan.capitalLeague.let { "${emojiMap[leagueToEmoji(it.name ?: "unranked")]!!} ${it.name ?: "Unranked"}" })
                        field {
                            name = "${emojiMap["crown"]} __**Leader**__"
                            value = "<@${ci.leader.id}>"
                        }
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }

    private fun leagueToEmoji(league: String) = league.split(" ").take(2).joinToString("") { it.lowercase() }
}
