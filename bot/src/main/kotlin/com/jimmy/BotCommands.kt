package com.jimmy

import com.jimmy.classes.channelsList
import com.jimmy.classes.reqsInjection
import com.jimmy.classes.roleAliasMap
import com.jimmy.database.ServerLogService
import com.jimmy.database.ServerLogType.SERVER_EXIT
import com.jimmy.database.UserDTO
import com.jimmy.database.UserService
import com.jimmy.klash.model.Player
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.entity.Member
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.guild.MemberJoinEvent
import dev.kord.core.event.guild.MemberLeaveEvent
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.get
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Instant

suspend fun MemberJoinEvent.memberJoinHandler() {
    val userService: UserService by inject(UserService::class.java)
    val serverLogService: ServerLogService by inject(ServerLogService::class.java)

    val _ = userService.addUserSafe(UserDTO(member.id.value, member.username))

    val logs = serverLogService.getServerLogsByUserId(member.id.value)

    if (logs.isNotEmpty()) {
        val latestExitLog = logs.filter { it.type == SERVER_EXIT }.maxByOrNull { it.timestamp }

        if (latestExitLog != null) {
            val roleIds = latestExitLog.roles.map { Snowflake(it) }

            roleIds.forEach { roleId ->
                member.addRole(roleId)
            }

            if (latestExitLog.nickname != null) {
                member.edit {
                    this.nickname = latestExitLog.nickname
                }
            }

            val _ = serverLogService.logUserServerJoin(member.id.value)

            val landChan = member.guild.getChannel(Snowflake(channelsList["landing"]!!)) as TextChannel
            landChan.createMessage { content = member.mention }
            landChan.createEmbed {
                title = "**Welcome Back To ${JimbotStorage.SERVER_NAME_WITH_EMOJI}**"
                color = getRandomColor()
                description = "Welcome Back! Your Previous Roles Have Been Restored." +
                        (if (latestExitLog.nickname != null) " Your Nickname Has Been Restored As Well." else "")
            }
            return
        }
    }

    member.addRole(Snowflake(roleAliasMap["newLns"]!!.id))
    member.addRole(Snowflake(roleAliasMap["member"]!!.id))

    val _ = serverLogService.logUserServerJoin(member.id.value)

    val landChan = member.guild.getChannel(Snowflake(channelsList["landing"]!!)) as TextChannel
    landChan.createMessage {
        content = member.mention
        embed {
            title = "**Welcome To ${JimbotStorage.SERVER_NAME_WITH_EMOJI}**"
            color = getRandomColor()
            description = "Check <#${channelsList["apply"]}> To Apply For A Clan!"
        }
    }
}

suspend fun MemberLeaveEvent.memberLeaveHandler(serverLogService: ServerLogService = get(ServerLogService::class.java)) {
    var roles: List<ULong>? = null
    var nickname: String? = null

    old?.let {
        roles = it.roleIds.map { rl -> rl.value }
        it.nickname?.let { nn -> nickname = nn }
    }

    val _ = serverLogService.logUserServerExit(
        userId = user.id.value,
        roles = roles ?: emptyList(),
        nickname = nickname,
    )
}

suspend fun addRmRoles(add: Boolean, member: Member, vararg roles: Snowflake) {
    if (add) roles.forEach { member.addRole(it) }
    else roles.forEach { member.removeRole(it) }
    manageNickname(member)
}

fun MessageBuilder.playerEmbeds(player: Player, ccResult: ChocolateClashResult, time: Instant = Clock.System.now()) {

    embed {
        title =
            "${JimbotStorage.emojiMap["memberhex"]} **${player.name}'s Profile** ${JimbotStorage.emojiMap["memberhex"]}"
        color = Color(0x2EC4B6)
        player.league?.iconUrls?.medium?.let {
            thumbnail { url = it }
        }
        field {
            inline = true
            value = "**Tag :** ${getPlayerTagWithLink(player)}\n" +
                    "**Clan :** ${getClanTagWithLink(player.clan)} ${ccResult.clanStatus?.let { "($it)" } ?: ""}\n" +
                    "**Role :** ${player.role?.name}"
        }
        timestamp = time
    } // Profile

    embed {
        title = "${JimbotStorage.emojiMap["devhex"]} **Chocolate Clash Status** ${JimbotStorage.emojiMap["devhex"]}"
        color = when {
            ccResult.susListClans.isNotEmpty() && ccResult.banList.isNotEmpty() -> Color(0xFF0000)
            ccResult.susListClans.isNotEmpty() || ccResult.banList.isNotEmpty() -> Color(0xFF952B)
            else -> Color(0x32DE8A)
        }
        field {
            inline = true
            name = "Link"
            value = getChocolateTagWithLink(player.tag)
        }

        if (ccResult.banList.isNotEmpty()) {
            dividerField()
            field {
                name = "${JimbotStorage.emojiMap["siren"]} Banned History ${JimbotStorage.emojiMap["siren"]}"
                value = ccResult.banList.joinToString("\n") { "`$it`" }
            }
        }

        if (ccResult.susListClans.isNotEmpty()) {
            dividerField()
            field {
                name =
                    "${JimbotStorage.emojiMap["magnifying"]} Suspicious Clan History ${JimbotStorage.emojiMap["magnifying"]}"
                value = ccResult.susListClans.joinToString("\n") { "`$it`" }
            }
        }
        timestamp = time
    } // CC Status

    embed {
        title = "${JimbotStorage.emojiMap["adminhex"]} **Player Stats** ${JimbotStorage.emojiMap["adminhex"]}"
        color = Color(0xF8FFE5)
        field {
            inline = true
            name = "__**General Stats**__"
            value = """
                **${JimbotStorage.emojiMap["th${player.townHallLevel}"]} TH :** ${player.townHallLevel}${getTHSuperScript(player.townHallWeaponLevel ?: 10)}
                **${JimbotStorage.emojiMap["xp"]} Exp :** ${player.expLevel}
                **${JimbotStorage.emojiMap["fullstar"]} Stars :** ${player.warStars}
            """.trimIndent()
        }

        field {
            inline = true
            name = "__**Attacks**__"
            value = """
                **${JimbotStorage.emojiMap["trophy"]} Trophies :** ${player.trophies}
                **${JimbotStorage.emojiMap["cocfight"]} Attacks :** ${player.attackWins}
                **${JimbotStorage.emojiMap["cocshield"]} Defenses :** ${player.defenseWins}
            """.trimIndent()
        }

        field {
            inline = true
            name = "__**Donations**__"
            value = """
                **${JimbotStorage.emojiMap["upvote"]} Donated:** ${player.donations}
                **${JimbotStorage.emojiMap["downvote"]} Received:** ${player.donationsReceived}
            """.trimIndent()
        }
        timestamp = time
    } // Stats

    embed {
        title = "${JimbotStorage.emojiMap["viphex"]} **Achievements** ${JimbotStorage.emojiMap["viphex"]}"
        color = Color(0xF56476)
        field {
            name = "__**Total Donations**__"
            value =
                "**${JimbotStorage.emojiMap["donatetroops"]} Troops :** ${player.getAchievement("Friend in Need")}\n" +
                        "**${JimbotStorage.emojiMap["donatespells"]} Spells :** ${player.getAchievement("Sharing is caring")}\n" +
                        "**${JimbotStorage.emojiMap["icblimp"]} Sieges :** ${player.getAchievement("Siege Sharer")}\n"
        }
        field {
            inline = true
            name = "**Best Trophies ${JimbotStorage.emojiMap["legendtrophy"]}**"
            value = "${player.bestTrophies}"
        }
        field {
            inline = true
            name = "**Clan Games ${JimbotStorage.emojiMap["cgman"]}**"
            value = player.getAchievement("Games Champion")
        }
        field { inline = true }
        field {
            inline = true
            name = "**CG Raided ${JimbotStorage.emojiMap["raid"]}**"
            value = player.getAchievement("Aggressive Capitalism")
        }
        field {
            inline = true
            name = "**CG Donated ${JimbotStorage.emojiMap["cccurrency"]}**"
            value = " ${player.clanCapitalContributions}"
        }
        field { inline = true }
        timestamp = time
    } // Achievements
}

fun playerReqsCheck(player: Player): Pair<Boolean, String> {
    val troops = player.troops.filter { it.village.name == "HOME_VILLAGE" }

    val mustHave =
        listOf(player.townHallLevel >= JimbotStorage.thRange.first) + JimbotStorage.requirements.requiredTroops.map { req ->
            val troop = troops.firstOrNull { it.name == req.key }
            (troop?.level ?: 0) >= req.value
        }
    val anyNum =
        JimbotStorage.requirements.optionalTroops.map { req ->
            val troop = troops.firstOrNull { it.name == req.key }
            (troop?.level ?: 0) >= req.value
        }

    return ((mustHave.all { it } && (anyNum.filter { it }.size >= JimbotStorage.requirements.optionalsRequired)) to reqsInjection(
        player.townHallLevel,
        mustHave + anyNum
    ))
}