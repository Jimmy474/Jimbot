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
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class PointsLeaderboard: BaseClanCommand() {
    override val description: String = "Get the points leaderboard for a clan's top 10 members"
    override val arguments = listOf(Argument(ArgumentType.Clan,false), Argument(ArgumentType.Integer, name = "limit"))

    override suspend fun execute(context: SlashCommandContext) {
        val defer = context.deferredPublic ?: return
        val tag = context.event.interaction.command.strings[ArgumentType.Clan.n] ?: throw JimbotException.MissingArgument("Missing Clan Tag Argument")
        val limit = context.event.interaction.command.integers["limit"] ?: 10

        defer.respond {
            leaderboardEmbed(tag,limit.toInt())
        }
    }

    @ButtonHandler("leaderboard","refresh:🔄")
    suspend fun ButtonInteractionCreateEvent.onRefresh(){
        interaction.deferPublicMessageUpdate()
        val embed = interaction.message.embeds.firstOrNull() ?: return
        val tag = embed.title?.split(" : ")?.getOrNull(1) ?: return
        val limit = embed.description?.split("\n")?.size ?: 10
        interaction.message.edit {
            components?.clear()
            leaderboardEmbed(tag,limit)
        }
    }

    private suspend fun MessageBuilder.leaderboardEmbed(tag: String, limit: Int) {
        val pointsService by inject<PointService>(PointService::class.java)
        val [clanName, pointRanks] = pointsService.getPointsForClan(tag, limit)
        var i = 1
        embed {
            title = "Points Leaderboard for Clan $clanName : $tag"
            description = pointRanks.joinToString("\n") { (val playerName, val points, val userId) ->
                "%d. `%8.2f` : %s - <@$userId>".format(i++, points, playerName)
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