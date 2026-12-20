package com.jimmy.commands.player

import com.jimmy.JimbotStorage
import com.jimmy.JimbotStorage.emojiMap
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.asSnowflake
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import dev.kord.common.Color
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.allowedMentions
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import java.nio.file.Path
import kotlin.io.path.exists

@SlashCommand
@AutoDefer
class FixFwaBase : BasePlayerCommand() {
	override val description: String = "sends the selected user a DM about fixing their fwa base with correct fwa base link"

	override val arguments: List<Argument> = listOf(
		Argument(ArgumentType.Player, false),
		Argument(ArgumentType.String, false, "message"),
		Argument(ArgumentType.TownHall, false)
	)

	override suspend fun execute(context: SlashCommandContext) {
		val response = context.deferredPublic ?: return
		val ps by inject<PlayerService>(PlayerService::class.java)

		with(context.event) {
			val tag = interaction.command.strings[ArgumentType.Player.n] ?: throw JimbotException.MissingArgument("Player Argument is missing")
			val message = interaction.command.strings["message"] ?: throw JimbotException.MissingArgument("Message Argument is missing")
			val th = interaction.command.integers[ArgumentType.TownHall.n] ?: throw JimbotException.MissingArgument("TownHall Argument is missing")

			val player = ps.getPlayer(tag) ?: throw JimbotException.InvalidArgument("Player with tag $tag not found")
			val user = interaction.guild.getMemberOrNull(player.userId.asSnowflake()) ?: throw JimbotException.MemberNotFound("User with id ${player.userId} not found")
			val dm = user.getDmChannelOrNull() ?: throw JimbotException.PermissionDenied("User <@${player.userId}> Does Not Allow DMs From Jimbot")

			dm.createMessage {
				val addImage = Path.of("./resources/images/th$th.png").let {
					if (it.exists()) {
						addFile(it)
						true
					} else {
						false
					}
				}
				embed {
					title = "${emojiMap["siren"]} Fix Your FWA Base for Player ${player.name} ~ ${player.id} ${emojiMap["siren"]}"
					description = message
					color = Color(0xFF0853)
					if (addImage) image = "attachment://th$th.png"
					field {
						name = "Action"
						value = "Either use the provided link to get correct fwa base for TH\$th or Fix your mistake manually."
					}
					field {
						name = "Notify Staff"
						value = "Let the clan staff know which method you used and a screenshot for proof"
					}
				}
				actionRow {
					linkButton(JimbotStorage.data.fwaBases["th$th"] ?: "") {
						label = "Correct FWA Base For TH$th"
					}
				}
			}

			response.respond {
				content = "User <@${player.userId}> Notified."
				allowedMentions {}
			}
		}
	}
}