package com.jimmy.commands.recruitment

import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.getChocolateLink
import com.jimmy.parseChocolatePage
import com.jimmy.playerEmbeds
import com.jimmy.withPrefix
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.core.behavior.interaction.respondPublic
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
class Cc : BaseRecruitmentCommand() {

    override val description: String = "Generates A Chocolate Clash Link"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.PlayerTag, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            //TODO: try the headless browser method to bypass cloudflare bot check
            val clashApi: ClashAPI by inject(ClashAPI::class.java)

            val playerTag = interaction.command.strings[ArgumentType.PlayerTag.n]?.withPrefix("#") ?: return

            val player = clashApi.getPlayer(playerTag)

            val client = HttpClient(CIO)
            val response = client.get(getChocolateLink(playerTag)).bodyAsText()
            client.close()
            val ccr = parseChocolatePage(player.clan?.name, response)

            interaction.respondPublic {
                playerEmbeds(player, ccr)
            }
        }
    }
}

