package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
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
                        description = CLAN_EMBED_MESSAGE
                            .replace("[1]", "${clan.clanCapital?.capitalHallLevel ?: 0}")
                            .replace(
                                "[2]",
                                clan.capitalLeague.let {
                                    "${
                                        emojiMap[(it.name ?: "unranked").replace(" ", "").lowercase()]!!
                                    } ${it.name ?: "Unranked"}"
                                })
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
}
