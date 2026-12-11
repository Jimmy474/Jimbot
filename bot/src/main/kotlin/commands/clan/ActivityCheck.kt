package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.JimbotException
import com.jimmy.classes.PointReason
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.commands.player.activitySummary
import com.jimmy.database.*
import com.jimmy.klash.api.KlashAPI
import com.jimmy.klash.model.ClanCapitalRaidSeason
import com.jimmy.klash.model.ClanWarResponse
import com.jimmy.klash.model.ClanWarState
import com.jimmy.klash.model.Village
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.channel.GuildMessageChannelBehavior
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import generated.ButtonIds
import kotlinx.coroutines.CompletableDeferred
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class ActivityCheck : BaseClanCommand() {
    override val description = "Checks player activity and awards penalty and reward points"
    override val arguments = listOf(Argument(ArgumentType.Clan,false))
    val userInput = mutableMapOf<String, CompletableDeferred<Boolean?>>()

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        val clanTag = context.event.interaction.command.strings[ArgumentType.Clan.n] ?: throw JimbotException.MissingArgument("Missing Clan Tag Argument")
        val api by inject<KlashAPI>(KlashAPI::class.java)
        val points by inject<PointService>(PointService::class.java)
        val clans by inject<ClanService>(ClanService::class.java)
        val clan = clans.getClanByTag(clanTag) ?: throw JimbotException.ClanNotFound()
        val tracked = clan.players.associateBy { it.id.uppercase() }

        val distributed = mutableListOf<PointService.Award>()

        val current = api.getClanCurrentWar(clanTag)
        if(current is ClanWarResponse.ClanWar) {
            distributed.addAll(checkWarActivity(context.event.interaction.channel, clan, current))
        }

        api.getClanCapitalRaidSeasons(clanTag).items.filter{ it.endTime.isAfter(clan.lastRaidSeasonUpdate) }.sortedByDescending{ it.endTime }.forEach{
            distributed.addAll(checkRaidActivity(tracked, it))
            val _ = clans.updateLastRaidSeasonUpdate(clan.id, it.endTime)
        }

        val donationDivisor = amount(PointReason.DONATIONS).coerceAtLeast(1f)
        val receivedDivisor = amount(PointReason.DONATIONS_RECEIVED).coerceAtLeast(1f)
        val cgDivisor = amount(PointReason.CLAN_GAMES).coerceAtLeast(1f)
        val legendDivisor = amount(PointReason.TROPHIES).coerceAtLeast(1f)
        val armyMultiplier = amount(PointReason.ARMY_LEVEL).coerceAtLeast(1f)
        val expMultiplier = amount(PointReason.EXP).coerceAtLeast(1f)
        for ((val id, val trackedData) in clan.players) {
            (
                val donations,
                val donationsReceived,
                val achievements,
                val troops,
                val spells,
                val heroes,
                val heroEquipment,
                val expLevel,
                val attackWins,
                val defenseWins,
                val legendStatistics,
                val leagueTier
            ) = api.getPlayer(id)
            val cgPoints = achievements.firstOrNull{ (val name1 = name, val village) -> village == Village.Home && name1 == "Games Champion" }?.value ?: 0
            val armyLevel = troops.sumOf { it.level } + spells.sumOf { it.level } + heroes.sumOf { it.level } + heroEquipment.sumOf { it.level }

            updateTrackedData(id, trackedData, "exp", expLevel.toLong(), expMultiplier, PointReason.EXP)?.let{distributed += it}
            updateTrackedData(id, trackedData, "clanGamesPoints", cgPoints, 1f / cgDivisor, PointReason.CLAN_GAMES)?.let{distributed += it}
            updateTrackedData(id, trackedData, "armyLevel", armyLevel.toLong(), armyMultiplier, PointReason.ARMY_LEVEL)?.let{distributed += it}
            updateTrackedData(id, trackedData, "donations", donations.toLong(), 1f / donationDivisor, PointReason.DONATIONS, true)?.let{distributed += it}
            updateTrackedData(id, trackedData, "multiplayer", (attackWins + defenseWins).toLong(), armyMultiplier, PointReason.MULTIPLAYER, true)?.let{distributed += it}
            updateTrackedData(id, trackedData, "donations_received", donationsReceived.toLong(), 1f / receivedDivisor, PointReason.DONATIONS_RECEIVED, true)?.let{distributed += it}
            val trp = legendStatistics?.currentSeason?.trophies?.toLong()?.let{
                if(leagueTier.id == 105000036) 5000 - it else it
            } ?: 0L
            updateTrackedData(id, trackedData, "legends", trp, 1f / legendDivisor, PointReason.TROPHIES, true)?.let{distributed += it}
        }

        val resp = response.respond {
            val idToName = tracked.values.associate{ it.id to it.name }
            embed{
                title = "Activity Check Results"
                description = if(distributed.isEmpty()) "No Results to Display" else distributed.groupBy { it.reason }.toList().joinToString("\n"){ [reason, awards] ->
                    awards.joinToString("\n","${reason.title}\n") { "> `%8.2f` : %s".format(it.points, idToName[it.playerId]) }
                }
            }
        }
        tracked.values.forEach {
            activitySummary(points, resp, it)
        }

    }

    suspend fun updateTrackedData(id: String, trackedData: Map<String, Long>, trackedId: String, newValue: Long, multiplier: Float, reason: PointReason, cycling: Boolean = false): PointService.Award? {
        val playerService by inject<PlayerService>(PlayerService::class.java)
        val points by inject<PointService>(PointService::class.java)
        val oldValue = trackedData[trackedId] ?: 0L
        var award: PointService.Award? = null

        if(newValue > oldValue){
            if(oldValue > 0L){
                val delta = newValue - oldValue
                award = PointService.Award(id, delta * multiplier, reason)
            }
        }else if(newValue < oldValue && cycling){
            award = PointService.Award(id, newValue * multiplier, reason)
            points.saveAwards(listOf(award))
        }else return null

        award?.let{
            points.saveAwards(listOf(it))
        }
        val _ = playerService.updateTrackedData(id, trackedId to newValue)
        return award
    }

    fun amount(reason: PointReason) = JimbotStorage.data.points[reason.name.lowercase()] ?: 0f

    suspend fun checkRaidActivity(tracked: Map<String, PlayerDTO>, season: ClanCapitalRaidSeason): List<PointService.Award> {
        val points by inject<PointService>(PointService::class.java)

        val awards = season.members?.mapNotNull { member ->
            tracked[member.tag.uppercase()]?.let { it.id to member }
        }?.flatMap { [id, member] ->
            listOf(
                PointService.Award(id, (member.attackLimit + member.bonusAttackLimit - member.attacks).coerceAtLeast(0) * amount(PointReason.MISSED_RAID_ATTACK), PointReason.MISSED_RAID_ATTACK),
                PointService.Award(id, member.attacks * amount(PointReason.RAID_ATTACK), PointReason.RAID_ATTACK),
            )
        } ?: emptyList()
        points.saveAwards(awards)
        return awards
    }

    suspend fun checkWarActivity(channel: GuildMessageChannelBehavior, clan: ClanDTO, war: ClanWarResponse.ClanWar): List<PointService.Award> {
        if(war.state != ClanWarState.WarEnded || war.endTime == clan.lastWarLogUpdate) return emptyList()
        val home = war.clan
        (val tag1 = tag, val name1 = name, val members) = war.opponent
        val points by inject<PointService>(PointService::class.java)
        val clans by inject<ClanService>(ClanService::class.java)

        channel.createMessage {
            content = "$name1 : $tag1"
            embed{
                title = "War Outcome Check"
                description = "Was this war Lose or Win?"
            }
            actionRow {
                interactionButton(ButtonStyle.Success, ButtonIds.ActivityCheck.WIN.id){
                    label = ButtonIds.ActivityCheck.WIN.title
                    emoji = DiscordPartialEmoji(name = ButtonIds.ActivityCheck.WIN.emoji)
                }
                interactionButton(ButtonStyle.Danger, ButtonIds.ActivityCheck.LOSE.id){
                    label = ButtonIds.ActivityCheck.LOSE.title
                    emoji = DiscordPartialEmoji(name = ButtonIds.ActivityCheck.LOSE.emoji)
                }
                interactionButton(ButtonStyle.Secondary, ButtonIds.ActivityCheck.MISMATCH.id){
                    label = ButtonIds.ActivityCheck.MISMATCH.title
                    emoji = DiscordPartialEmoji(name = ButtonIds.ActivityCheck.MISMATCH.emoji)
                }
                interactionButton(ButtonStyle.Danger, ButtonIds.ActivityCheck.BLACKLISTED.id){
                    label = ButtonIds.ActivityCheck.BLACKLISTED.title
                    emoji = DiscordPartialEmoji(name = ButtonIds.ActivityCheck.BLACKLISTED.emoji)
                }
            }
        }

        val loseWar = userInput.getOrPut(tag1){ CompletableDeferred() }.await()

        if (home.members.isEmpty() || members.isEmpty()) return emptyList()
        val tracked = clan.players.associateBy { it.id.uppercase() }

        val awards = home.members.flatMap { (val tag, val mapPosition, val bestOpponentAttack, val attacks) ->
            val player = tag.uppercase().let { tracked[it] } ?: return@flatMap emptyList()
            val result = mutableListOf<PointService.Award>()

            fun add(reason: PointReason, value: Float) { result.add(PointService.Award(player.id, value, reason)) }

            val size = attacks?.size ?: 0
            add(PointReason.MISSED_WAR_ATTACK, ((war.attacksPerMember ?: 1) - size).coerceAtLeast(0) * amount(PointReason.MISSED_WAR_ATTACK))
            add(PointReason.WAR_ATTACK, size * amount(PointReason.WAR_ATTACK))
            if (loseWar == true && bestOpponentAttack?.stars == 3) add(PointReason.LOSE_WAR_3_STAR, amount(PointReason.LOSE_WAR_3_STAR))

            val mirror = members.find { it.mapPosition == mapPosition }?.tag
            if (mirror != null && !attacks.isNullOrEmpty() && attacks.none { it.defenderTag.equals(mirror, true) }){
                add(PointReason.DIDNT_ATTACK_MIRROR, -amount(PointReason.DIDNT_ATTACK_MIRROR))
            }
            result
        }

        points.saveAwards(awards)
        val _ = clans.updateLastWarLogUpdate(clan.id, war.endTime)
        return awards
    }

    @ButtonHandler("activity_check","win:✅","lose:❌","mismatch:🎲","blacklisted:☠️")
    suspend fun ButtonContext.onWinWar(){
        val split = event.interaction.message.content.split(":")
        val name = split.getOrNull(0)?.trim() ?: return
        val clanId = split.getOrNull(1)?.trim() ?: return
        event.interaction.deferPublicMessageUpdate()
        userInput[clanId]?.complete(when(buttonId){
            ButtonIds.ActivityCheck.WIN -> true
            ButtonIds.ActivityCheck.LOSE -> false
            else -> null
        })
        event.interaction.message.edit {
            content = "$name : $clanId War Was ${when(buttonId){
                ButtonIds.ActivityCheck.WIN -> "Win"
                ButtonIds.ActivityCheck.LOSE -> "Lose"
                else -> "Not FWA"
            }}"
            components = mutableListOf()
        }
    }

}
