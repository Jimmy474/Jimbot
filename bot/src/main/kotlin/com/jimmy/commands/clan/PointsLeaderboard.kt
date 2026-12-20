package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PointService
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import generated.ButtonIds
import generated.ModalIds
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class PointsLeaderboard: BaseClanCommand() {
    override val description: String = "Get the points leaderboard for a clan's top 10 members"
    override val arguments = listOf(
        Argument(ArgumentType.Clan,false),
        Argument(ArgumentType.Integer, name = "limit"),
        Argument(ArgumentType.Date, name = "before"),
        Argument(ArgumentType.Date, name = "after"),
    )

    val format = DateTimeComponents.Format {
        year()
        char('-')
        monthNumber()
        char('-')
        day()
    }

    val pointsService by inject<PointService>(PointService::class.java)

    override suspend fun execute(context: SlashCommandContext) {
        val defer = context.deferredPublic ?: return
        val tag = context.event.interaction.command.strings[ArgumentType.Clan.n] ?: throw JimbotException.MissingArgument("Missing Clan Tag Argument")
        val limit = context.event.interaction.command.integers["limit"]?.toInt() ?: 10
        val before = context.event.interaction.command.strings["before"]?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }
        val after = context.event.interaction.command.strings["after"]?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }
        val paging = getPaging(limit)

        if(limit !in 1..30) throw JimbotException.InvalidArgument("Limit must be between `1` to `30`")

        paging.fromMap(mapOf(
            "tag" to tag,
            "pageSize" to "$limit",
            "before" to before?.toString(),
            "after" to after?.toString(),
        ))
        defer.respond {
            paging.render()
        }
    }

    @ButtonHandler("leaderboard", "previous:◀️", "refresh:🔄", "next:▶️")
    suspend fun ButtonContext.onLeaderboardPaging() = getPaging().buttonHandler()

    @ButtonHandler("leaderboard", "jump:🔼")
    suspend fun ButtonContext.onJump() = getPaging().onJumpHandler()

    @ModalHandler("points_leaderboard_jump",["page"])
    suspend fun ModalSubmitInteractionCreateEvent.onJump() = getPaging().onJumpModalSubmit()

    private fun getPaging(initialPageSize: Int = 10): Paging<PointService.PointRank, PointsFilter> = Paging(
        PointsFilter("", initialPageSize),
        {
            val clanName = JimbotStorage.clansMap[it.tag]?.name ?: ""
            "Points Leaderboard for $clanName"
        },
        { pointsService.getPointsPageCountForClan(it.tag, it.pageSize, it.before, it.after) },
        { page, filter ->
            pointsService.getPointsForClan(filter.tag, page + 1, filter.pageSize, filter.before, filter.after)
        },
        PageConfig(
            ButtonIds.Leaderboard.PREVIOUS,
            ButtonIds.Leaderboard.REFRESH,
            ButtonIds.Leaderboard.JUMP,
            ButtonIds.Leaderboard.NEXT,
            ModalIds.PointsLeaderboardJump
        ){ i, (val playerName, val points, val userId) ->
            "%d. `%8.2f` : `%15s` - <@$userId>".format(i, points, playerName)
        }
    )

    class PointsFilter(var tag: String = "",limit: Int) : PagingFilter(limit) {
        override fun customFilterValues() = mapOf("tag" to tag)
        override fun readCustomFilterValues(values: Map<String, String?>) {
            tag = values["tag"] ?: ""
        }
    }
}