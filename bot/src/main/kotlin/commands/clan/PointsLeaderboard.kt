package com.jimmy.commands.clan

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PointService
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.allowedMentions
import dev.kord.rest.builder.message.embed
import generated.ButtonIds
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Instant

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

    override suspend fun execute(context: SlashCommandContext) {
        val defer = context.deferredPublic ?: return
        val tag = context.event.interaction.command.strings[ArgumentType.Clan.n] ?: throw JimbotException.MissingArgument("Missing Clan Tag Argument")
        val limit = context.event.interaction.command.integers["limit"] ?: 10
        val before = context.event.interaction.command.strings["before"]?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }
        val after = context.event.interaction.command.strings["after"]?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }

        defer.respond {
            leaderboardEmbed(tag,limit.toInt(), before, after)
        }
    }

    @ButtonHandler("leaderboard","refresh:🔄")
    suspend fun ButtonInteractionCreateEvent.onRefresh(){
        interaction.deferPublicMessageUpdate()
        val embed = interaction.message.embeds.firstOrNull() ?: return
        val tag = embed.fields.firstOrNull { it.name == "Tag" }?.value ?: return
        val limit = embed.fields.firstOrNull { it.name == "Limit" }?.value?.toIntOrNull() ?: 10
        val before = embed.fields.firstOrNull { it.name == "Before" }?.value?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }
        val after = embed.fields.firstOrNull { it.name == "After" }?.value?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }
        interaction.message.edit {
            components?.clear()
            leaderboardEmbed(tag,limit,before,after)
        }
    }

    private suspend fun MessageBuilder.leaderboardEmbed(tag: String, limit: Int, before: Instant?, after: Instant?) {
        val pointsService by inject<PointService>(PointService::class.java)
        val [clanName, pointRanks] = pointsService.getPointsForClan(tag, limit, before, after)
        var i = 1
        embed {
            title = "Points Leaderboard for Clan $clanName"
            field{
                name = "Tag"
                value = tag
                inline = true
            }
            field{
                name = "Limit"
                value = limit.toString()
                inline = true
            }
            if(before != null){
                field {
                    name = "Before"
                    value = before.format(format)
                    inline = true
                }
            }
            if(after != null){
                field {
                    name = "After"
                    value = after.format(format)
                    inline = true
                }
            }
            field {
                name = "Leaderboard"
                value = pointRanks.joinToString("\n") { (val playerName, val points, val userId) ->
                    "%d. `%8.2f` : %s - <@$userId>".format(i++, points, playerName)
                }
            }
        }
        allowedMentions{}
        actionRow {
            interactionButton(ButtonStyle.Primary,ButtonIds.Leaderboard.REFRESH.id){
                label = ButtonIds.Leaderboard.REFRESH.title
                emoji = DiscordPartialEmoji(name = ButtonIds.Leaderboard.REFRESH.emoji)
            }
        }
    }
}