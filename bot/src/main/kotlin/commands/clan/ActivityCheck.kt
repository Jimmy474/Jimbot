package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.PointReason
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
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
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
    val userInput = mutableMapOf<String, CompletableDeferred<Boolean>>()

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredPublic ?: return
        val clanTag = context.event.interaction.command.strings[ArgumentType.Clan.n] ?: run {
            response.respond { content = "Clan is required." }
            return
        }
        val api by inject<KlashAPI>(KlashAPI::class.java)
        val playerService by inject<PlayerService>(PlayerService::class.java)
        val clans by inject<ClanService>(ClanService::class.java)
        val points by inject<PointService>(PointService::class.java)
        val clan = clans.getClanByTag(clanTag)
        if (clan == null) {
            response.respond { content = "Clan not found." }
            return
        }
        val config = JimbotStorage.data.points
        points.pruneOlderThan(config["points_expiry"]?.toInt() ?: 30)
        val tracked = clan.players.associateBy { it.id.uppercase() }

        val current = api.getClanCurrentWar(clanTag)
        if(current is ClanWarResponse.ClanWar) {
            checkWarActivity(context.event.interaction.channel, clan, current)
        }

        api.getClanCapitalRaidSeasons(clanTag).items.filter{ it.endTime.isAfter(clan.lastRaidSeasonUpdate) }.sortedByDescending{ it.endTime }.forEach{
            checkRaidActivity(tracked, it)
            val _ = clans.updateLastRaidSeasonUpdate(clan.id, it.endTime)
        }

        val donationDivisor = amount(PointReason.DONATIONS).coerceAtLeast(1f)
        val receivedDivisor = amount(PointReason.DONATIONS_RECEIVED).coerceAtLeast(1f)
        val cgDivisor = amount(PointReason.CLAN_GAMES)
        for ((val id, val donations1 = donations, val donationsReceived1 = donationsReceived, val clanGamesPoints) in clan.players) {
            (val donations, val donationsReceived, val achievements) = api.getPlayer(id)
            val delta = if(donations1 > donations) donations else donations - donations1
            val deltaReceived = if(donationsReceived1 > donationsReceived) donationsReceived else donationsReceived - donationsReceived1

            points.recordDonations(id, delta, deltaReceived, donationDivisor, receivedDivisor)
            val _ = playerService.updateDnR(id, donations, donationsReceived)

            val cgPoints = achievements.firstOrNull{ it.village == Village.Home && it.name == "Games Champion" }?.value ?: 0
            if(cgPoints > clanGamesPoints){
                if(clanGamesPoints > 0L){
                    val cgDelta = cgPoints - clanGamesPoints
                    points.saveAwards(listOf(PointService.Award(id, cgDelta / cgDivisor, PointReason.CLAN_GAMES)))
                }
                val _ = playerService.updateClanGamePoints(id, cgPoints)
            }
        }

        val resp = response.respond { content = "Activity check complete" }
        tracked.values.forEach {
            activitySummary(points, resp, it)
        }

    }

    fun amount(reason: PointReason) = JimbotStorage.data.points[reason.name.lowercase()] ?: 0f

    suspend fun checkRaidActivity(tracked: Map<String, PlayerDTO>, season: ClanCapitalRaidSeason) {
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
    }

    suspend fun checkWarActivity(channel: GuildMessageChannelBehavior, clan: ClanDTO, war: ClanWarResponse.ClanWar){
        if(war.state != ClanWarState.WarEnded || war.endTime == clan.lastWarLogUpdate) return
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
            }
        }

        val loseWar = userInput.getOrPut(tag1){ CompletableDeferred() }.await()

        if (home.members.isEmpty() || members.isEmpty()) return
        val tracked = clan.players.associateBy { it.id.uppercase() }

        val awards = home.members.flatMap { (val tag, val mapPosition, val bestOpponentAttack, val attacks) ->
            val player = tag.uppercase().let { tracked[it] } ?: return@flatMap emptyList()
            val result = mutableListOf<PointService.Award>()

            fun add(reason: PointReason, value: Float) { result.add(PointService.Award(player.id, value, reason)) }

            val size = attacks?.size ?: 0
            add(PointReason.MISSED_WAR_ATTACK, ((war.attacksPerMember ?: 1) - size).coerceAtLeast(0) * amount(PointReason.MISSED_WAR_ATTACK))
            add(PointReason.WAR_ATTACK, size * amount(PointReason.WAR_ATTACK))
            if (loseWar && bestOpponentAttack?.stars == 3) add(PointReason.LOSE_WAR_3_STAR, amount(PointReason.LOSE_WAR_3_STAR))

            val mirror = members.find { it.mapPosition == mapPosition }?.tag
            if (mirror != null && !attacks.isNullOrEmpty() && attacks.none { it.defenderTag.equals(mirror, true) }){
                add(PointReason.DIDNT_ATTACK_MIRROR, -amount(PointReason.DIDNT_ATTACK_MIRROR))
            }
            result
        }

        points.saveAwards(awards)
        val _ = clans.updateLastWarLogUpdate(clan.id, war.endTime)
    }

    @ButtonHandler("activity_check","win:✅")
    suspend fun ButtonInteractionCreateEvent.onWinWar(){
        val clanId = interaction.message.content.split(":").getOrNull(1)?.trim() ?: return
        interaction.deferPublicMessageUpdate()
        userInput[clanId]?.complete(true)
        interaction.message.edit {
            content = "$content War Was Win"
            components = mutableListOf()
        }
    }

    @ButtonHandler("activity_check","lose:❌")
    suspend fun ButtonInteractionCreateEvent.onLoseWar(){
        val clanId = interaction.message.content.split(":").getOrNull(1)?.trim() ?: return
        interaction.deferPublicMessageUpdate()
        userInput[clanId]?.complete(false)
        interaction.message.edit {
            content = "$content War Was Lose"
            components = mutableListOf()
        }
    }

}
/*

War(clan=WarClan(destructionPercentage=4.04, tag=#2PLCG0QLG, name=Dark•Death√, badgeUrls=BadgeUrls(small=https://api-assets.clashofclans.com/badges/70/wNRxa9oRUc7zoMQF6Jz51luYbr8r7wp4xPWaYOyk4NA.png, medium=https://api-assets.clashofclans.com/badges/200/wNRxa9oRUc7zoMQF6Jz51luYbr8r7wp4xPWaYOyk4NA.png, large=https://api-assets.clashofclans.com/badges/512/wNRxa9oRUc7zoMQF6Jz51luYbr8r7wp4xPWaYOyk4NA.png), clanLevel=18, attacks=4, stars=7, expEarned=0, members=[WarMember(tag=#QLYQQVQGU, name=Atharv, mapPosition=11, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GJLG8GL0G, name=루시아스, mapPosition=48, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#JVJLCL8Y, name=Permutation, mapPosition=9, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QRR99LGY, name=LazyRogue, mapPosition=5, townhallLevel=18, opponentAttacks=1, bestOpponentAttack=WarAttack(order=3, attackerTag=#QUGQ2PGY, defenderTag=#QRR99LGY, stars=2, destructionPercentage=65.0, duration=144), attacks=[]), WarMember(tag=#LPL28QRJV, name=Humiliator_5000, mapPosition=19, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GGG2JUR02, name=perfecshen, mapPosition=40, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#22RCVLC82, name=☘️ᴸᵉᵖʳᵉᶜʰᵃᵘⁿ☘️, mapPosition=8, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2YL02LVV0, name=jun, mapPosition=23, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#U0PL0JRY, name=Pickle Rick, mapPosition=30, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8U9LUCRR2, name=[尊]GodBlue神, mapPosition=42, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GGL2YJYLY, name=Noobinator_3000, mapPosition=35, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#PC2GQG8JU, name=Alks, mapPosition=16, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#28UQQRV2G, name=ClanQiNator1000, mapPosition=15, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QJPJU2CQU, name=DanteAditya, mapPosition=41, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#9CV02UQY9, name=T$0®Y, mapPosition=31, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GUCU0VGLC, name=hezzii, mapPosition=14, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2QJQYU8R9, name=D00M1N4T0R, mapPosition=17, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#PGRQ9UG8, name=PaperKnight, mapPosition=3, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LPVCQ8RY, name=yuvraj sinh, mapPosition=24, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8LCP20229, name=RTE, mapPosition=39, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Y0RJYGCU2, name=DEAD EYE, mapPosition=34, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#829VQ2GPL, name=009, mapPosition=10, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R0RJVL00L, name=Rusher, mapPosition=47, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LL0CP2RUP, name=Ryuu Tatsumakii, mapPosition=49, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GVU0JLUJ0, name=Joanth, mapPosition=22, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#9JQV9J9Q0, name=MR.DARK NIGHT, mapPosition=45, townhallLevel=14, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GGCJVPJL8, name=Oops*, mapPosition=46, townhallLevel=14, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2CPPU2CYY, name=JIMMY, mapPosition=2, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8RCG0LGR2, name=Shigea, mapPosition=6, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R8JPVY0Y, name=ᴇ ʀ ɪ ᴄ, mapPosition=1, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[WarAttack(order=1, attackerTag=#R8JPVY0Y, defenderTag=#P2289GUC, stars=3, destructionPercentage=100.0, duration=101), WarAttack(order=2, attackerTag=#R8JPVY0Y, defenderTag=#2PGJ2UUQC, stars=1, destructionPercentage=2.0, duration=7)]), WarMember(tag=#Y9U0VJQL2, name=3XT3RM1N4T0R, mapPosition=28, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R0RCGY0P2, name=shen, mapPosition=33, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2GYVVCJ9R, name=⚡GabsBunny06⚡, mapPosition=29, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#82G9GV2GG, name=PJAY #2, mapPosition=21, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YP9Y9UVL2, name=CLASHER, mapPosition=20, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GJGLU0U0R, name=Oops, mapPosition=38, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R8L2R00YP, name=orionoro, mapPosition=18, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8QQJLLPGU, name=JIMMY 2, mapPosition=43, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R2URLGQLU, name=McLaren2000, mapPosition=50, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#890R0QGV9, name=prince yash, mapPosition=27, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GL2GQUR0V, name=eRadicator_9000, mapPosition=26, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R8JYR08YP, name=shenV, mapPosition=36, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#9PVLG8VG, name=ichigo, mapPosition=13, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#9C8CL9P28, name=Vy®ka, mapPosition=7, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YCVRJ02Y0, name=Ericson#21, mapPosition=44, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[WarAttack(order=4, attackerTag=#YCVRJ02Y0, defenderTag=#GCGRRCU0L, stars=3, destructionPercentage=100.0, duration=79), WarAttack(order=5, attackerTag=#YCVRJ02Y0, defenderTag=#P2289GUC, stars=1, destructionPercentage=2.0, duration=6)]), WarMember(tag=#YCRG8GQL8, name=KingCrypted, mapPosition=37, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GJ8YRQ8L9, name=CheapTrig, mapPosition=25, townhallLevel=17, opponentAttacks=1, bestOpponentAttack=WarAttack(order=6, attackerTag=#PY8022JC, defenderTag=#GJ8YRQ8L9, stars=2, destructionPercentage=54.0, duration=34), attacks=[]), WarMember(tag=#9UYGRL0P2, name=Ghost Rider, mapPosition=32, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YJLPYRYVQ, name=Robin3K, mapPosition=12, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QJ2JGCJYL, name=Joanie, mapPosition=4, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[])]), teamSize=50, attacksPerMember=2, opponent=WarClan(destructionPercentage=2.38, tag=#2LYURUQQ, name=vMas, badgeUrls=BadgeUrls(small=https://api-assets.clashofclans.com/badges/70/TRmKFGGcvjhyDEvs7bDRlxDLO9IX9r4WD9Zg4GAmjLs.png, medium=https://api-assets.clashofclans.com/badges/200/TRmKFGGcvjhyDEvs7bDRlxDLO9IX9r4WD9Zg4GAmjLs.png, large=https://api-assets.clashofclans.com/badges/512/TRmKFGGcvjhyDEvs7bDRlxDLO9IX9r4WD9Zg4GAmjLs.png), clanLevel=38, attacks=2, stars=4, expEarned=0, members=[WarMember(tag=#J2GULUR9, name=KeLu@NG MaN™, mapPosition=34, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#UYCUYPVC, name=Adidu, mapPosition=16, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#VYCPQU9G, name=Hakim, mapPosition=47, townhallLevel=11, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#288Y9Q29P, name=DMC, mapPosition=13, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QPRL9CYCP, name=Ammar Hr, mapPosition=35, townhallLevel=14, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#28QJ8U8PU, name=Frostboy, mapPosition=30, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2PGJ2UUQC, name=Carter Slade, mapPosition=2, townhallLevel=19, opponentAttacks=1, bestOpponentAttack=WarAttack(order=2, attackerTag=#R8JPVY0Y, defenderTag=#2PGJ2UUQC, stars=1, destructionPercentage=2.0, duration=7), attacks=[]), WarMember(tag=#GCGRRCU0L, name=Ammar Lr, mapPosition=44, townhallLevel=12, opponentAttacks=1, bestOpponentAttack=WarAttack(order=4, attackerTag=#YCVRJ02Y0, defenderTag=#GCGRRCU0L, stars=3, destructionPercentage=100.0, duration=79), attacks=[]), WarMember(tag=#GY08CJ89, name=Kapten Ramos™, mapPosition=7, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#L92LY0CL2, name=HiBaRa❌NiCo, mapPosition=42, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Q09CUGG2P, name=RGM, mapPosition=19, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#P82LCYJC, name=KaZuMa, mapPosition=20, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#PY8022JC, name=Fynoz, mapPosition=25, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[WarAttack(order=6, attackerTag=#PY8022JC, defenderTag=#GJ8YRQ8L9, stars=2, destructionPercentage=54.0, duration=34)]), WarMember(tag=#22JRJLG8U, name=Rock Ooo, mapPosition=8, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LCRULY280, name=pieArtery_GK™, mapPosition=49, townhallLevel=10, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8YPJ8YP29, name=janskie, mapPosition=17, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QQJRURLQQ, name=AboyJai, mapPosition=43, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Q290GCC0L, name=LYXPS, mapPosition=36, townhallLevel=14, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GL9P9R8U8, name=Ammar Gr, mapPosition=38, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#9Y9UPGU92, name=Rhin, mapPosition=15, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Q8VRUL9CY, name=Okuhara, mapPosition=32, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#G2G8VPG22, name=Tokki, mapPosition=33, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LJCP9C9Y, name=SiR.jOhN_5255, mapPosition=6, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#UVPPJ29L, name=⭕Dr.MiÑioÑ⭕™️, mapPosition=45, townhallLevel=12, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#U2PGJGJJ, name=kimber, mapPosition=50, townhallLevel=9, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2YYLC0Q2U, name=K.D.K, mapPosition=12, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#20UCLVUCY, name=idyla, mapPosition=10, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QUV8VCQP, name=--jiemmy--, mapPosition=28, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#RYV0RC8C, name=T[OBI]TO, mapPosition=23, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YCP98QG0, name=H@Wk £y£ ™®, mapPosition=11, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YR82R8YGG, name=ᴀʀᴇꜰ, mapPosition=29, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QUGQ2PGY, name=nienie, mapPosition=5, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[WarAttack(order=3, attackerTag=#QUGQ2PGY, defenderTag=#QRR99LGY, stars=2, destructionPercentage=65.0, duration=144)]), WarMember(tag=#LGCUQQVRL, name=_IH$@N_, mapPosition=27, townhallLevel=16, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Q8PPPC8R, name=chemical, mapPosition=40, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LVJR202R0, name=Ameer17, mapPosition=18, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QJL8CQRLP, name=Ammar Ir, mapPosition=48, townhallLevel=10, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8QGVVRQQ, name=Ammar Sr, mapPosition=3, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Y02222Y9, name=Muaaz, mapPosition=39, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#G9CVLCPPR, name=( TOK CU ), mapPosition=21, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#P2289GUC, name=Ammar jr, mapPosition=1, townhallLevel=19, opponentAttacks=2, bestOpponentAttack=WarAttack(order=1, attackerTag=#R8JPVY0Y, defenderTag=#P2289GUC, stars=3, destructionPercentage=100.0, duration=101), attacks=[]), WarMember(tag=#8GC80U02V, name=® HERO ®, mapPosition=9, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#R89CLVJGV, name=MalmSteenZ, mapPosition=26, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#YYPGRQUY, name=Dasnike Wolf, mapPosition=41, townhallLevel=13, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GQJY8Y9L, name=PADEVA, mapPosition=14, townhallLevel=18, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#2UPUYRQCJ, name=MRBAWANG, mapPosition=46, townhallLevel=12, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#GPQQJJUQG, name=SPIKE, mapPosition=4, townhallLevel=19, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#8U0Q8QR89, name=iRHIN, mapPosition=24, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#QP2CVLU2V, name=Ammar Vr, mapPosition=31, townhallLevel=15, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#LJPQV0Q0Y, name=gP, mapPosition=22, townhallLevel=17, opponentAttacks=0, bestOpponentAttack=null, attacks=[]), WarMember(tag=#Q2829VY88, name=Ammar Kr, mapPosition=37, townhallLevel=14, opponentAttacks=0, bestOpponentAttack=null, attacks=[])]), startTime=20261119T032355.000Z, state=IN_WAR, endTime=20261120T032355.000Z, preparationStartTime=20261118T035535.000Z)

*/