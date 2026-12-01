package com.jimmy.commands.clan

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import com.jimmy.database.PlayerDTO
import com.jimmy.database.PlayerService
import com.jimmy.klash.api.KlashAPI
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.ComponentType
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.MessageFlag
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.cache.data.ChatComponentData
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.component.textDisplay
import dev.kord.rest.builder.message.container
import dev.kord.rest.builder.message.messageFlags
import generated.ButtonIds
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
        val nameNotMatching = mutableListOf<NameNotMatching>()
        val notInDiscord = mutableListOf<NotInDiscord>()

        for ([_, players] in allPlayers) {
            val notInFamily = players.filterNot{
                cs.doesClanExist(cApi.getPlayer(it.id).also{ cp ->
                    if(it.name != cp.name) nameNotMatching.add(NameNotMatching(it.name, it.id, cp.name))
                }.clan?.tag ?: return@filterNot false)
            }

            if(notInFamily.size == players.size){
                notInFamilyClan.addAll(notInFamily)
            }else if(notInFamily.isNotEmpty()){
                partialNotInFamilyClan.addAll(notInFamily)
            }
        }

        cs.getAllTags().forEach { cTag ->
            (val memberList, val cName = name) = cApi.getClan(cTag)
            val nID = ps.filterNotByTag(memberList.map { it.tag })
            memberList.filter { it.tag in nID }.forEach { (val pName = name, val tag) ->
                notInDiscord.add(NotInDiscord(cName, tag, pName))
            }
        }

        response.respond{
            messageFlags {
                +MessageFlag.IsComponentsV2
            }
            if(notInFamilyClan.isNotEmpty()){
                var i = 1
                container{
                    accentColor = Color(0xff0853)
                    textDisplay{
                        val nIFS = notInFamilyClan.groupBy { it.userMention }.toList().joinToString("\n"){ (val first, val second) ->
                            second.joinToString("\n","${i++}. $first\n") { "> ${it.name} - ${it.id}" }
                        }
                        content = "## Registered Players Entirely Not In Family Clan\n$nIFS"
                    }
                }
            }
            if(partialNotInFamilyClan.isNotEmpty()){
                var i = 1
                container{
                    accentColor = Color(0xff8503)
                    textDisplay{
                        val nIFS = partialNotInFamilyClan.groupBy { it.userMention }.toList().joinToString("\n"){ (val first, val second) ->
                            second.joinToString("\n","${i++}. $first\n") { "> ${it.name} - ${it.id}" }
                        }
                        content = "## Registered Players Partially Not In Family Clan\n$nIFS"
                    }
                }
            }
            if (notInDiscord.isNotEmpty()){
                container{
                    accentColor = Color(0xff0853)
                    textDisplay{
                        val nID = notInDiscord.groupBy { it.clanName }.toList().joinToString("\n"){ (val first, val second) ->
                            second.joinToString("\n","${first}\n") { "> ${it.playerName} - ${it.playerTag}" }
                        }
                        content = "## Players Not In Discord\n$nID"
                    }
                }
            }
            if(nameNotMatching.isNotEmpty()){
                container{
                    accentColor = Color(0xff8503)
                    textDisplay{
                        val nNM = nameNotMatching.joinToString("\n"){
                            "${it.dbName.padEnd(15,' ')} | ${it.playerTag.padEnd(15,' ')} | ${it.playerName.padEnd(15, ' ')}"
                        }
                        content = "## Players Name Not Matching With In Game Name\n```\nDB Name         | Player Tag      | Actual Name    \n$nNM\n```"
                    }
                    actionRow {
                        interactionButton(ButtonStyle.Primary,ButtonIds.ValidCheck.FIX_NAMES.id){
                            label = ButtonIds.ValidCheck.FIX_NAMES.title
                            emoji = DiscordPartialEmoji(name = ButtonIds.ValidCheck.FIX_NAMES.emoji)
                        }
                    }
                }
            }
            if(notInFamilyClan.isEmpty() && partialNotInFamilyClan.isEmpty()){
                container{
                    textDisplay{
                        content = "## All Players are valid"
                    }
                }
            }
        }
    }

    @ButtonHandler("valid_check","fix_names:✅")
    suspend fun ButtonInteractionCreateEvent.onFixNames(){
        val def = interaction.deferPublicResponse()
        val message = interaction.message
        val ps by inject<PlayerService>(PlayerService::class.java)

        val textContent = message.data.components.value
            ?.filter { it.type == ComponentType.Container }
            ?.flatMap { it.components.value ?: emptyList() }
            ?.filter { it.type == ComponentType.TextDisplay }
            ?.filterIsInstance<ChatComponentData>()
            ?.firstOrNull { it.content.value?.startsWith("## Players Name Not Matching With In Game Name") == true }
            ?.content
            ?.value

        val parsedRows = textContent
            ?.substringAfter("```\n", "")
            ?.substringBefore("\n```", "")
            ?.lines()
            ?.drop(1)
            ?.filter { it.isNotBlank() }
            ?.map { line ->
                val parts = line.split(" | ")
                NameNotMatching(parts[0].trim(), parts[1].trim(), parts[2].trim())
            }.orEmpty()

        println("Parsed Rows: $parsedRows")
        ps.fixNames(parsedRows)
        def.respond { content = "Names Fixed" }
    }

    data class NotInDiscord(val clanName: String, val playerTag: String, val playerName: String)
    data class NameNotMatching(val dbName: String, val playerTag: String, val playerName: String)
}