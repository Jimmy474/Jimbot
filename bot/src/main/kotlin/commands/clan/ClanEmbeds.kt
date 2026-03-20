package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getCocClanLink
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class ClanEmbeds : BaseClanCommand() {
    override val description: String = "Sends Clan Embeds"

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val cApi by inject<ClashAPI>(ClashAPI::class.java)

            interaction.respondPublic {
                JimbotStorage.clansList.forEach { entry ->
                    val clan = cApi.getClan(entry.tag)
                    embed {
                        title = "${entry.name} ~ ${entry.tag}"
                        url = getCocClanLink(entry.tag)
                        clan.badgeUrls.large?.let { thumbnail { url = it } }
                        color = Color(0x478500)
                        description = JimbotStorage.data.clanEmbed
                            .replace("[1]", "${clan.clanCapital?.capitalHallLevel ?: 0}")
                            .replace(
                                "[2]",
                                clan.capitalLeague.let { "${JimbotStorage.emojiMap[leagueToEmoji(it.name ?: "unranked")]!!} ${it.name ?: "Unranked"}" })
                        field {
                            name = "${JimbotStorage.emojiMap["crown"]} __**Leader**__"
                            value = "<@${entry.leader.id}>"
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
