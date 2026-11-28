package com.jimmy.commands.clan

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import com.jimmy.klash.api.KlashAPI
import dev.kord.common.Color
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class ValidCheck: BaseClanCommand() {
    override val description = "Checks if all linked players are still in the clan or not"

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        val cs by inject<ClanService>(ClanService::class.java)
        val ps by inject<PlayerService>(PlayerService::class.java)
        val cApi by inject<KlashAPI>(KlashAPI::class.java)
        val allPlayers = ps.getPlayersWithClan().groupBy { it.userMention }

        val partialNotInFamilyClan = mutableListOf<PlayerDTO>()
        val notInFamilyClan = mutableListOf<PlayerDTO>()

        for ([_, players] in allPlayers) {
            val notInFamily = players.mapNotNull{
                cApi.getPlayer(it.id).clan?.let{ actualClan ->
                    val clan = cs.getClanByTag(actualClan.tag)
                    return@mapNotNull if(clan != null) null else it
                }
                it
            }
            if(notInFamily.size == players.size){
                notInFamilyClan.addAll(notInFamily)
            }else if(notInFamily.isNotEmpty()){
                partialNotInFamilyClan.addAll(notInFamily)
            }
        }

        response.respond{
            if(notInFamilyClan.isNotEmpty()){
                var i = 1
                embed{
                    title = "Players Entirely Not In Family Clan"
                    color = Color(0xff0853)
                    description = notInFamilyClan.groupBy { it.userMention }.toList().joinToString("\n"){ (val first, val second) ->
                        second.joinToString("\n","${i++}. $first\n") { "> ${it.name} - ${it.id}" }
                    }
                }
            }
            if(partialNotInFamilyClan.isNotEmpty()){
                var i = 1
                embed{
                    title = "Players Partially Not In Family Clan"
                    color = Color(0xff8503)
                    description = partialNotInFamilyClan.groupBy { it.userMention }.toList().joinToString("\n"){ (val first, val second) ->
                        second.joinToString("\n","${i++}. $first\n") { "> ${it.name} - ${it.id}" }
                    }
                }
            }
            if(notInFamilyClan.isEmpty() && partialNotInFamilyClan.isEmpty()){
                embed{
                    title = "All Players are valid"
                }
            }
        }
    }
}