package com.jimmy.commands.player

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.classes.PointReason
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import com.jimmy.database.PointService
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.behavior.interaction.response.PublicMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
@AutoDefer
class GivePoints: BasePlayerCommand(){
    override val description: String = "Give points to a player."

    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.Player, false),
        Argument(ArgumentType.Reason, false)
    )

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        with(context.event){
            val playerTag = interaction.command.strings[ArgumentType.Player.n] ?: throw JimbotException.MissingArgument()
            val reason = PointReason.valueOf(interaction.command.strings[ArgumentType.Reason.n] ?: throw JimbotException.MissingArgument())

            val ps by inject<PlayerService>(PlayerService::class.java)
            val points by inject<PointService>(PointService::class.java)

            val player = ps.getPlayer(playerTag) ?: throw JimbotException.PlayerNotFound()
            val amount = JimbotStorage.data.points[reason.name.lowercase()] ?: 0f
            val _ = points.addPoint(playerTag, amount, reason)

            val response = response.respond {
                content = "Successfully gave $amount points to ${player.name} for ${reason.name}"
            }
            activitySummary(points, response, player)
        }
    }
}

suspend fun activitySummary(points: PointService, response: PublicMessageInteractionResponseBehavior, player: PlayerDTO, onlyWarning: Boolean = true){
    response.createPublicFollowup {
        activityEmbed(points, player, onlyWarning)
    }
}

suspend fun MessageBuilder.activityEmbed(points: PointService, player: PlayerDTO, onlyWarning: Boolean = true) {
    val newPoints = points.getSummary(player.id)
    val total = newPoints.values.sum()
    val penaltyLimit = JimbotStorage.data.points["penalty_limit"] ?: 0f
    val isInactive = total <= penaltyLimit

    if(!isInactive && onlyWarning) return
    embed {
        title = if (isInactive) {
            "${JimbotStorage.emojiMap["siren"]} Warning ${JimbotStorage.emojiMap["siren"]}"
        } else {
            "${JimbotStorage.emojiMap["greentick"]} Player Active ${JimbotStorage.emojiMap["greentick"]}"
        }
        color = if (isInactive) Color(0xff8503) else Color(0x80cc03)
        if (isInactive) description = "Player ${player.name} has exceeded the penalty limit of $penaltyLimit"
        newPoints.forEach { [reason, points] ->
            field { name = "${reason.name} : $points" }
        }
        field { name = "Total : $total" }
        timestamp = Clock.System.now()
    }

}