package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanDTO
import com.jimmy.getCocClanLink
import com.jimmy.klash.api.KlashAPI
import dev.kord.common.Color
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.MessageFlag
import dev.kord.common.entity.MessageFlags
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.component.ContainerBuilder
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.component.section
import dev.kord.rest.builder.message.container
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class ClanEmbeds : BaseClanCommand() {
    override val description: String = "Sends Clan Embeds"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanTag = interaction.command.strings[ArgumentType.Clan.n]
            val filteredClans = JimbotStorage.clansList.filter {
                clanTag == null || it.tag.equals(clanTag, ignoreCase = true)
            }
            val deferred = context.deferredPublic ?: return

            if (filteredClans.isEmpty()) {
                deferred.respond { content = "No matching clans found." }
                return
            }

            val chunks = filteredClans.chunked(5)

            val response = deferred.respond {
                flags = MessageFlags(MessageFlag.IsComponentsV2)
                chunks.first().forEach { entry ->
                    container {
                        generateClanContainer(entry)
                    }
                }
            }

            chunks.drop(1).forEach { chunk ->
                response.createPublicFollowup {
                    flags = MessageFlags(MessageFlag.IsComponentsV2)
                    chunk.forEach { entry ->
                        container {
                            generateClanContainer(entry)
                        }
                    }
                }
            }
        }
    }

    private suspend fun ContainerBuilder.generateClanContainer(entry: ClanDTO) {
        val cApi by inject<KlashAPI>(KlashAPI::class.java)
        (val badgeUrls, val clanCapital, val capitalLeague) = cApi.getClan(entry.tag)
        val thRange = "${JimbotStorage.emojiMap["th${entry.thMin}"]}TH${entry.thMin} - ${JimbotStorage.emojiMap["th${entry.thMax}"]}TH${entry.thMax}"

        val descriptionText = JimbotStorage.data.clanEmbed
            .replace("[1]", "${clanCapital.capitalHallLevel ?: 0}")
            .replace("[2]", capitalLeague.let { "${JimbotStorage.emojiMap[leagueToEmoji(it.name)]!!} ${it.name}" })
            .replace("[3]", if (entry.isFWA) "FWA" else "Future FWA")
            .replace("[4]", thRange)

        accentColor = Color(0x478500)

        section {
            textDisplay {
                content = buildString {
                    appendLine("### [${entry.name} ~ ${entry.tag}](${getCocClanLink(entry.tag)})")
                    appendLine(descriptionText)
                    appendLine("${JimbotStorage.emojiMap["crown"]} **Leader:** <@${entry.leader.id}>")
                }
            }

            badgeUrls.large.let { badgeUrl ->
                thumbnailAccessory {
                    url = badgeUrl
                }
            }
        }

        actionRow {
            linkButton(getCocClanLink(entry.tag)) {
                label = "Open ${entry.name} In Game"
                emoji = DiscordPartialEmoji(name = "🛡️")
            }
        }
    }

    private fun leagueToEmoji(league: String) = league.split(" ").take(2).joinToString("") { it.lowercase() }
}
