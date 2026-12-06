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
import dev.kord.core.behavior.interaction.response.PublicMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import dev.turingcomplete.textcaseconverter.StandardTextCases
import dev.turingcomplete.textcaseconverter.StandardWordsSplitters
import dev.turingcomplete.textcaseconverter.toTextCase
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
@AutoDefer
class GivePoints: BasePlayerCommand(){
    override val description: String = "Give points to a player."

    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.Player, false),
        Argument(ArgumentType.Float, false, "amount"),
        Argument(ArgumentType.Enum, true, "reason", PointReason.entries.map { it.n to it.name })
    )

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        with(context.event){
            val playerTag = interaction.command.strings[ArgumentType.Player.n] ?: throw JimbotException.MissingArgument("Player Is Missing")
            val amount = interaction.command.numbers["amount"]?.toFloat() ?: throw JimbotException.MissingArgument("Amount Is Missing")
            val reason = interaction.command.strings["reason"]?.let { r -> PointReason.entries.find { it.n == r } } ?: PointReason.CUSTOM

            val ps by inject<PlayerService>(PlayerService::class.java)
            val points by inject<PointService>(PointService::class.java)

            val player = ps.getPlayer(playerTag) ?: throw JimbotException.PlayerNotFound()
            val _ = points.addPoint(playerTag, amount, reason)

            val response = response.respond {
                content = "Successfully gave $amount points to ${player.name}"
            }
            activitySummary(points, response, player)
        }
    }
}

suspend fun activitySummary(points: PointService, response: PublicMessageInteractionResponseBehavior, player: PlayerDTO, onlyWarning: Boolean = true) {
    val summary = points.getActivitySummary(player.id)

    if (!summary.isInactive && onlyWarning) return
    response.createPublicFollowup {
        activityEmbed(summary, player)
    }
}

fun MessageBuilder.activityEmbed(summary: PointService.ActivitySummary, player: PlayerDTO) {
    embed {
        title = if (summary.isInactive) {
            "${JimbotStorage.emojiMap["siren"]} Warning ${JimbotStorage.emojiMap["siren"]}"
        } else {
            "${JimbotStorage.emojiMap["greentick"]} Player Active ${JimbotStorage.emojiMap["greentick"]}"
        }
        color = if (summary.isInactive) Color(0xff8503) else Color(0x80cc03)
        description =
            if (summary.isInactive) "Player ${player.name} has exceeded the penalty limit of ${summary.penaltyLimit}"
            else summary.points.entries.joinToString("\n") { [reason, points] ->
                "`%8.2f` : %s".format(points, reason.name.toTextCase(StandardTextCases.PASCAL_SNAKE_CASE, StandardWordsSplitters.UNDERSCORE).replace("_", " "))
            }

        field {
            name = "Total"
            value = "${summary.total}"
        }
        timestamp = Clock.System.now()
    }
}