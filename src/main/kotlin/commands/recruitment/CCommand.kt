package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.core.behavior.interaction.response.respond
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import org.koin.java.KoinJavaComponent.inject

class CCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = C
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.PlayerTag, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val ack = interaction.deferPublicResponse()
            //TODO: try the headless browser method to bypass cloudflare bot check
            val clashApi: ClashAPI by inject(ClashAPI::class.java)

            val playerTag = interaction.command.strings[ArgumentType.PlayerTag.n]?.withPrefix("#") ?: return

            val player = clashApi.getPlayer(playerTag)

            val client = HttpClient(CIO)
            val response = client.get(getChocolateLink(playerTag)).bodyAsText()
            client.close()
            val ccr = parseChocolatePage(player.clan?.name, response)

            ack.respond {
                playerEmbeds(player, ccr)
            }
        }
    }
}

