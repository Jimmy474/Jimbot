package com.jimmy.commands.player

import com.jimmy.ButtonIds
import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.GUILD_ID
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import com.jimmy.valueOfOrNull
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.Member
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class WarWeightList : BasePlayerCommand() {

    override val description: String = "Sends A List Of All Users With War Weights"
    override val arguments: List<Argument> = listOf(Argument(Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return

            interaction.respondPublic {
                wwListMessage(0, clanTag, interaction.user.asMember())
            }
        }
    }

    suspend fun MessageBuilder.wwListMessage(page: Int, clanTag: String, member: Member) {
        val clan = JimbotStorage.clansMap[clanTag] ?: run {
            content = "Clan Not Found"
            return
        }
        val ps by inject<PlayerService>(PlayerService::class.java)
        val fullList = ps.getPlayersByClanId(clan.id)
        val players = getPagedList(page, fullList) ?: run {
            content = "Page $page Not Found"
            return
        }
        embeds = mutableListOf()
        components = mutableListOf()
        content = "War Weight List For ${clan.name} : ${clan.tag}"
        embed {
            title = "Page [${page + 1} / ${fullList.size / 25 + 1}]"
            players.groupBy { it.userId }.entries.forEachIndexed { i, (userId, playerDTOS) ->
                field {
                    var j = 1
                    value = "${i + 1}. <@$userId>\n" + playerDTOS.joinToString("\n") { player ->
                        "`${j++}.` `${player.name}` : `${player.warWeight}` : ${player.lastUpdatedOnStamp}"
                    }
                }
            }
            authorFooter(member)
            timestamp = Clock.System.now()
        }
        actionRow {
            interactionButton(ButtonStyle.Secondary, ButtonIds.WWListPrevPage.name) {
                emoji = DiscordPartialEmoji(name = ButtonIds.WWListPrevPage.emoji)
                disabled = page == 0
            }
            interactionButton(ButtonStyle.Secondary, ButtonIds.WWListNextPage.name) {
                emoji = DiscordPartialEmoji(name = ButtonIds.WWListNextPage.emoji)
                disabled = page == fullList.size / 25
            }
            interactionButton(ButtonStyle.Secondary, ButtonIds.WWListRefresh.name) {
                emoji = DiscordPartialEmoji(name = ButtonIds.WWListRefresh.emoji)
            }
        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        with(context.event) {
            val bId = Enum.valueOfOrNull<ButtonIds>(interaction.componentId) ?: return false
            return when (bId) {
                ButtonIds.WWListPrevPage -> editList(-1)
                ButtonIds.WWListNextPage -> editList(1)
                ButtonIds.WWListRefresh -> editList(0)
                else -> false
            }
        }

    }

    suspend fun ButtonInteractionCreateEvent.editList(next: Int): Boolean {
        val page = Regex("\\[\\d+ / \\d+]")
            .find(interaction.message.embeds[0].title ?: "")
            ?.value
            ?.removeSurrounding("[", "]")
            ?.split(" / ")
            ?.first()
            ?.toIntOrNull()
            ?: run {
                log.info("page couldn't be found in title")
                return false
            }
        val clanTag = interaction.message.content.split(" : ").last().trim()

        interaction.message.edit {
            wwListMessage(page + next - 1, clanTag, interaction.user.asMember(GUILD_ID))
        }
        interaction.deferPublicMessageUpdate()
        return true
    }

    fun getPagedList(desiredPage: Int, players: List<PlayerDTO>) = players.chunked(25).getOrNull(desiredPage)
}