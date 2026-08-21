package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanDTO
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

class ClanEmbedsCommand : BaseClanCommand() {
    override val sub: SubCommandType = ClanEmbeds
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val clanTag = interaction.command.strings[ArgumentType.Clan.n]
            response.respond {
                JimbotStorage.clansList.filter { clanTag == null || it.tag.equals(clanTag, ignoreCase = true) }
                    .forEach { entry ->
                        embed {
                            generateClanEmbed(entry)
                        }
                    }

                actionRow {
                    JimbotStorage.clansList.filter { clanTag == null || it.tag.equals(clanTag, ignoreCase = true) }.forEach {
                        linkButton(getCocClanLink(it.tag)) {
                            label = "Open ${it.name} In Game"
                            emoji = DiscordPartialEmoji(name = "🛡️")
                        }
                    }
                }
            }
        }
    }

    context(evt: GuildChatInputCommandInteractionCreateEvent)
    private fun EmbedBuilder.generateClanEmbed(entry: ClanDTO) {
        val cApi by inject<ClashAPI>(ClashAPI::class.java)
        val clan = cApi.getClan(entry.tag)
        val thRange = "${JimbotStorage.emojiMap["th${entry.thMin}"]}TH${entry.thMin} - ${JimbotStorage.emojiMap["th${entry.thMax}"]}TH${entry.thMax}"

        title = "${entry.name} ~ ${entry.tag}"
        url = getCocClanLink(entry.tag)
        clan.badgeUrls.large?.let { thumbnail { url = it } }
        color = Color(0x478500)
        description = JimbotStorage.data.clanEmbed
            .replace("[1]", "${clan.clanCapital?.capitalHallLevel ?: 0}")
            .replace("[2]", clan.capitalLeague.let { "${JimbotStorage.emojiMap[leagueToEmoji(it.name ?: "unranked")]!!} ${it.name ?: "Unranked"}" })
            .replace("[3]", if (entry.isFWA) "FWA" else "Future FWA")
            .replace("[4]", thRange)
        field {
            name = "${JimbotStorage.emojiMap["crown"]} __**Leader**__"
            value = "<@${entry.leader.id}>"
        }
        timestamp = Clock.System.now()
        authorFooter()
    }

    private fun leagueToEmoji(league: String) = league.split(" ").take(2).joinToString("") { it.lowercase() }
}
