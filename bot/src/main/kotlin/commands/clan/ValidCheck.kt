package com.jimmy.commands.clan

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import com.jimmy.klash.api.KlashAPI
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
        val allPlayers = ps.getPlayers()

        val notInFamilyClan = mutableListOf<PlayerDTO>()

        for (it in allPlayers) {
            val actualClan = cApi.getPlayer(it.id).clan ?: continue
            val clan = cs.getClanByTag(actualClan.tag)
            if(clan == null) notInFamilyClan.add(it)
        }

        if(notInFamilyClan.isNotEmpty()){
            response.respond{
                embed{
                    title = "Players Not In Family Clan"
                    description = notInFamilyClan.joinToString("\n") {
                        "${it.name} - ${it.id} : ${it.userMention}"
                    }
                }
            }
        }else{
            response.respond{
                embed{
                    title = "All Players are valid"
                }
            }
        }
    }
}