package com.jimmy.commands.player

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.classes.ArgumentType.Clan
import com.jimmy.classes.ArgumentType.Integer
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import generated.ButtonIds
import generated.ModalIds
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class WarWeightList : BasePlayerCommand() {

    override val description: String = "Sends A List Of All Users With War Weights"
    override val arguments: List<Argument> = listOf(Argument(Clan, false), Argument(Integer,true,"limit"))
    val ps by inject<PlayerService>(PlayerService::class.java)

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        with(context.event) {
            val clanTag = interaction.command.strings[Clan.n] ?: throw JimbotException.MissingArgument("Clan Argument is Missing")
            val limit = interaction.command.integers["limit"]?.toInt() ?: 10
            val paging = getPaging(limit)

            paging.fromMap(mapOf("tag" to clanTag, "pageSize" to "$limit"))
            response.respond {
                paging.render()
            }
        }
    }

//    suspend fun MessageBuilder.wwListMessage(page: Int, clanTag: String, member: Member) {
//        (val id, val name1 = name, val tag) = JimbotStorage.clansMap[clanTag] ?: run {
//            content = "Clan Not Found"
//            return
//        }
//        val fullList = ps.getPlayersByClanId(id)
//        val players = getPagedList(page, fullList) ?: run {
//            content = "Page $page Not Found"
//            return
//        }
//        embeds = mutableListOf()
//        components = mutableListOf()
//        content = "War Weight List For $name1 : $tag"
//        embed {
//            title = "Page [${page + 1} / ${fullList.size / 25 + 1}]"
//            players.groupBy { it.userId }.entries.forEachIndexed { i, [userId, playerDTOS] ->
//                field {
//                    var j = 1
//                    value = "${i + 1}. <@$userId>\n" + playerDTOS.joinToString("\n") { player ->
//                        "`${j++}.` `${player.name}` : `${player.warWeight}` : ${player.lastUpdatedOnStamp}"
//                    }
//                }
//            }
//            authorFooter(member)
//            timestamp = Clock.System.now()
//        }
//        actionRow {
//            interactionButton(ButtonStyle.Secondary, ButtonIds.WarWeight.PREV.id) {
//                emoji = DiscordPartialEmoji(name = ButtonIds.WarWeight.PREV.emoji)
//                disabled = page == 0
//            }
//            interactionButton(ButtonStyle.Secondary, ButtonIds.WarWeight.NEXT.id) {
//                emoji = DiscordPartialEmoji(name = ButtonIds.WarWeight.NEXT.emoji)
//                disabled = page == fullList.size / 25
//            }
//            interactionButton(ButtonStyle.Secondary, ButtonIds.WarWeight.REFRESH.id) {
//                emoji = DiscordPartialEmoji(name = ButtonIds.WarWeight.REFRESH.emoji)
//            }
//        }
//    }

    @ButtonHandler("war_weight", "previous:◀️", "refresh:🔄", "next:▶️")
    suspend fun ButtonContext.onLeaderboardPaging() = getPaging().buttonHandler()

    @ButtonHandler("war_weight", "jump:🔼")
    suspend fun ButtonContext.onJump() = getPaging().onJumpHandler()

    @ModalHandler("war_weight_list_jump",["page"])
    suspend fun ModalSubmitInteractionCreateEvent.onJump() = getPaging().onJumpModalSubmit()

//    suspend fun ButtonInteractionCreateEvent.editList(next: Int): Boolean {
//        val page = Regex("\\[\\d+ / \\d+]")
//            .find(interaction.message.embeds[0].title ?: "")
//            ?.value
//            ?.removeSurrounding("[", "]")
//            ?.split(" / ")
//            ?.first()
//            ?.toIntOrNull()
//            ?: run {
//                log.info("page couldn't be found in title")
//                return false
//            }
//        val clanTag = interaction.message.content.split(" : ").last().trim()
//
//        interaction.deferPublicMessageUpdate()
//        interaction.message.edit {
//            wwListMessage(page + next - 1, clanTag, interaction.user.asMember(GUILD_ID))
//        }
//        return true
//    }
//
//    fun getPagedList(desiredPage: Int, players: List<PlayerDTO>) = players.chunked(25).getOrNull(desiredPage)

    private fun getPaging(initialPageSize: Int = 10): Paging<PlayerDTO, WWListFilter> = Paging(
        WWListFilter("", initialPageSize),
        {
            val clanName = JimbotStorage.clansMap[it.tag]?.name ?: ""
            "War Weight List For clan $clanName"
        },
        {
            ps.getPlayersPageCountByClanId(JimbotStorage.clansMap[it.tag]?.id ?: return@Paging 0, it.pageSize)
        },
        { page, filter ->
            ps.getPlayersByClanId(JimbotStorage.clansMap[filter.tag]?.id ?: return@Paging emptyList(), page + 1, filter.pageSize)
        },
        PageConfig(
            ButtonIds.WarWeight.PREVIOUS,
            ButtonIds.WarWeight.REFRESH,
            ButtonIds.WarWeight.JUMP,
            ButtonIds.WarWeight.NEXT,
            ModalIds.WarWeightListJump
        ){ i, player ->
            "%d. `%03d` : `%15s` - <@${player.userId}>".format(i, player.warWeight, player.name)
        }
    )

    class WWListFilter(var tag: String = "",limit: Int) : PagingFilter(limit) {
        override fun customFilterValues() = mapOf("tag" to tag)
        override fun readCustomFilterValues(values: Map<String, String?>) {
            tag = values["tag"] ?: ""
        }
    }
}