package com.jimmy

import com.jimmy.classes.RoleGroup
import com.jimmy.classes.roleAliasMap
import com.jimmy.commands.clan.getPlayerToClanList
import com.jimmy.database.ClanDTO
import com.jimmy.klash.model.Player
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.response.DeferredEphemeralMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.DeferredMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.interaction.response.MessageInteractionResponse
import dev.kord.core.event.interaction.ActionInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.addFile
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.select.Elements
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.io.path.exists
import kotlin.math.pow
import kotlin.math.round
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant

fun getRandomColor(): Color = Color(Random.nextInt(0x1000000))
fun String.withPrefix(prefix: String) = if (startsWith(prefix)) this else "$prefix$this"

inline fun <reified E : Enum<E>> Enum.Companion.valueOfOrNull(name: String): E? =
    enumValues<E>().find { it.name.equals(name, ignoreCase = true) }

@Suppress("D")
fun parseChocolatePage(clanName: String?, html: String): ChocolateClashResult {
    val doc = Jsoup.parse(html)

    val allTables = doc.getElementsByTag("table")
    val clanTable = findTableContainingValue(allTables, "Timestamp")?.firstElementChild()
    val banTable = findTableContainingValue(allTables, "Metadata")?.firstElementChild()

    val susListClans = mutableSetOf<String>()
    val banList = mutableListOf<String>()
    var ccn: String? = null

    if (clanTable != null) {
        for ([i, child] in clanTable.children().withIndex()) {
            if (i == 0 || i == clanTable.childrenSize() - 1) continue
            if (clanName != null && child.child(2).text().contains(clanName)) ccn =
                child.child(2).text().substringAfter('(').substringBeforeLast(')')

            if (child.child(2).getElementsByAttribute("style")
                    .any { it.attribute("style")?.value?.contains("red") == true }
            ) {
                susListClans.add(child.child(2).text())
            }
        }
    }

    if (banTable != null) {
        for ([i, child] in banTable.children().withIndex()) {
            if (i == 0) continue
            banList.add(child.child(1).text())
        }
    }

    return ChocolateClashResult(ccn, susListClans, banList)
}

fun findTableContainingValue(tables: Elements, value: String): Element? {
    for (table in tables) {
        val rows = table.select("tr")
        for (row in rows) {
            if (row.text().contains(value, ignoreCase = true)) {
                return table
            }
        }
    }

    return null
}

data class ChocolateClashResult(
    val clanStatus: String? = null,
    val susListClans: MutableSet<String> = mutableSetOf(),
    val banList: MutableList<String> = mutableListOf(),
)

fun Instant.formatDateTime(pattern: String = "dd MMM, yyyy - HH:mm:ss z"): String {
    val zonedTime = this.toJavaInstant().atZone(ZoneOffset.UTC)
    val formatter = DateTimeFormatter.ofPattern(pattern)
    return zonedTime.format(formatter)
}

fun getInitialAlignedDelay(duration: Duration): Duration {
    val now = Clock.System.now()
    val millis = now.toEpochMilliseconds()

    return when (duration) {
        1.minutes -> (60000 - (millis % 60000)).milliseconds
        10.minutes -> (600000 - (millis % 600000)).milliseconds
        1.hours -> (3600000 - (millis % 3600000)).milliseconds
        else -> duration
    }
}


fun getNextChangeTime(duration: Duration): String {
    val current = LocalDateTime.now()
    val next = current.plusSeconds(duration.absoluteValue.inWholeSeconds)
    return next.format(DateTimeFormatter.ofPattern("${if (next.dayOfMonth != current.dayOfMonth) "yyyy, MMM dd " else ""}HH:mm:ss"))
}

fun dateDiffSuffix(hasDuration: Boolean, start: Instant, end: Instant?): String {
    val current = Clock.System.now()

    return when {
        !hasDuration || current < start -> {
            "In ${getDurationString((current - start).absoluteValue)}"
        }

        end != null -> {
            val diffE = getDurationString((current - end).absoluteValue)
            if (current in start..end) "Ending $diffE"
            else "Ended $diffE Ago"
        }

        else -> ""
    }
}

fun getDurationString(d: Duration): String {
    return if (d.inWholeMinutes < 60) {
        "${d.inWholeMinutes}M"
    } else if (d.inWholeHours < 24) {
        "${d.inWholeHours}H ${d.inWholeMinutes % 60}M"
    } else if (d.inWholeDays < 31) {
        "${d.inWholeDays}D ${d.inWholeHours % 24}H"
    } else {
        "Soon In Future"
    }
}

fun getTHSuperScript(level: Int): String {
    return when (level) {
        0 -> "\u2070"
        1 -> "\u00B9"
        2 -> "\u00B2"
        3 -> "\u00B3"
        4 -> "\u2074"
        5 -> "\u2075"
        6 -> "\u2076"
        7 -> "\u2077"
        8 -> "\u2078"
        9 -> "\u2079"
        else -> ""
    }
}

fun Player.getAchievement(name: String) = "${this.achievements.find { it.name == name }?.value ?: "Not Found"}"

suspend fun Message.removeActionRows() {
    this.edit {
        components = mutableListOf()
    }
}

suspend fun EmbedBuilder.authorFooter(msg: Message) {
    footer {
        icon = msg.author?.avatar?.cdnUrl?.toUrl()
        text = msg.getAuthorAsMember().let { "By ${it.nickname ?: it.username}" }
    }
}

context(eb: EmbedBuilder, evt: GuildChatInputCommandInteractionCreateEvent)
fun authorFooter() {
    eb.footer {
        icon = evt.interaction.user.avatar?.cdnUrl?.toUrl()
        text = evt.interaction.user.let { "By ${it.nickname ?: it.username}" }
    }
}

fun EmbedBuilder.authorFooter(member: Member) {
    footer {
        icon = member.avatar?.cdnUrl?.toUrl()
        text = "By ${member.nickname ?: member.username}"
    }
}

fun EmbedBuilder.dividerField() {
    field {
        value = (0..7).joinToString("") { "${JimbotStorage.emojiMap["divider"]}" }
    }
}

fun getAccountCreationTimestamp(userId: Snowflake): Long = ((userId.value shr 22).toLong() + 1420070400000L) / 1000

suspend fun getTopRole(member: Member): String =
    member.roles.toList().filterNot { it.name.matches("--------[a-zA-Z0-9 ]+--------".toRegex()) }
        .maxByOrNull { it.rawPosition }?.mention ?: "Unknown"

fun MessageBuilder.thLinkEmbed(th: Long) {
    val addImage = Path.of("./resources/images/th$th.png").let {
        if (it.exists()) {
            addFile(it)
            true
        } else false
    }
    embed {
        title = "FWA Base Link For Town Hall $th"
        color = JimbotStorage.spots.firstOrNull { it.th.toLong() == th }?.color
        description = JimbotStorage.data.fwaBases["th$th"] ?: "No FWA Base Found"
        if (addImage) image = "attachment://th$th.png"
    }
}

fun getMessageLink(guildId: ULong, msg: Message): String =
    "https://discord.com/channels/$guildId/${msg.channelId.value}/${msg.id.value}"

suspend fun manageNickname(member: Member) {
    val nick =
        (member.nickname ?: member.username).replace(Regex("^[a-zA-Z0-9]+ ~ "), "").replace(Regex("\\[[0-9]+]$"), "")

    val prefixedRoleIds = JimbotStorage.roleGroups.flatMap { it.roles }
        .filter { it.prefix != null }
        .toSet()

    val relevantRoles = member.guild.getMember(member.id).roles.toList()
        .mapNotNull { role -> prefixedRoleIds.firstOrNull { it.id == role.id.value }?.let { role to it.prefix } }
        .sortedByDescending { it.first.rawPosition }

    val highestRole = relevantRoles.firstOrNull()
    if (highestRole == null || JimbotStorage.roleGroupMap["Clan"]!!.isRoleInGroup(highestRole.first)) {
        getPlayerToClanList(member.id.value, true).takeIf { it.isNotEmpty() }?.let{
            manageClanNicknames(member, it)
        }
    } else {
        member.edit {
            nickname = "${highestRole.second} ~ $nick"
        }
    }

}

suspend fun manageRoleGroupSeparators(member: Member, group: RoleGroup) {
    val roleIds = member.guild.getMember(member.id).roleIds
    val relevantRoles = roleIds.filter { rid -> group.isRoleInGroup(rid.value) }

    if (relevantRoles.isNotEmpty() && group.separator.sf !in roleIds) member.addRole(group.separator.sf)
    if (relevantRoles.isEmpty() && group.separator.sf in roleIds) member.removeRole(group.separator.sf)
}

suspend fun manageRoleGroupSeparators(member: Member, groupName: String) {
    val group = JimbotStorage.roleGroupMap[groupName] ?: return
    manageRoleGroupSeparators(member, group)
}

suspend fun updateMemberRoleGroup(member: Member, roleAlias: String?, groupName: String, skipRename: Boolean = false) {
    val group = JimbotStorage.roleGroupMap[groupName] ?: return

    val expectedRole = roleAlias?.let {
        group.roles.find { (val name, val aliases) ->
            name.equals(roleAlias, ignoreCase = true) || aliases.any {
                it.equals(
                    roleAlias,
                    ignoreCase = true
                )
            }
        } ?: return
    }

    for (role in group.roles) {
        if (role.id == expectedRole?.id) {
            if (!member.roleIds.contains(Snowflake(role.id))) {
                member.addRole(Snowflake(role.id))
            }
        } else {
            if (member.roleIds.contains(Snowflake(role.id))) {
                member.removeRole(Snowflake(role.id))
            }
        }
    }
    manageRoleGroupSeparators(member, group)
    if (!skipRename) manageNickname(member)
}

suspend fun manageClanRoles(member: Member, roleAliases: List<String>) {
    val group = JimbotStorage.roleGroupMap["Clan"] ?: return

    val relevantRoleIds = member.roleIds.filter { roleId -> group.isRoleInGroup(roleId.value) }.toMutableSet()
    group.roles.forEach { (val id, val aliases) ->
        if (aliases.any { it in roleAliases }) {
            member.addRole(Snowflake(id))
            relevantRoleIds.add(Snowflake(id))
        } else {
            member.removeRole(Snowflake(id))
            relevantRoleIds.remove(Snowflake(id))
        }
    }

    if (relevantRoleIds.isNotEmpty() && group.separator.sf !in member.roleIds) {
        member.addRole(group.separator.sf)
    } else if (relevantRoleIds.isEmpty() && group.separator.sf in member.roleIds) {
        member.removeRole(group.separator.sf)
    }
}

suspend fun manageClanNicknames(member: Member, p2c: List<Pair<Player, ClanDTO>>) {
    (val first, val second) = p2c.maxBy { it.first.townHallLevel }
    val clanPrefix = p2c.map { it.second }.distinct()
    val clanBit = clanPrefix.fold(0) { acc, dTO -> acc or (1 shl dTO.id.toInt()) }
    member.edit {
        this.nickname = "${second.abbreviation} ~ ${first.name}" + if (clanPrefix.size == 1) "" else " [$clanBit]"
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.hierarchyUpdate(
    member: Member,
    group: String,
    promote: Boolean,
    response: DeferredEphemeralMessageInteractionResponseBehavior
) {
    JimbotStorage.roleGroupMap[group]?.let { group ->
        val roleIds = member.roleIds.toMutableList()
        val currentRole = roleIds.firstOrNull { roleId -> group.roles.any { it.id == roleId.value } }

        if (currentRole == null && !promote) {
            response.respond {
                embed {
                    title = "Unable To Demote"
                    description = "${member.mention} Does Not Have A Role From ${group.name} Group"
                    color = Color(0xFF0000)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
            return
        }

        val nextRoleIndex = currentRole?.let {
            group.roles.indexOfFirst { r -> r.id == it.value } + if (promote) -1 else 1
        } ?: (group.roles.size - 1)

        if (promote && nextRoleIndex < 0) {
            response.respond {
                embed {
                    title = "Unable To Promote"
                    description = "${member.mention} Is Already At The Highest Rank In ${group.name}"
                    color = Color(0xFFFF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        } else if (!promote && nextRoleIndex > group.roles.size - 1) {
            member.removeRole(currentRole!!)
            manageNickname(member)
            response.respond {
                embed {
                    title = "Demoted Out Of Leadership"
                    description = "${member.mention} Is No Longer In The ${group.name} Group"
                    color = Color(0xFFFF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        } else {
            val nextRole = group.roles[nextRoleIndex]

            if (currentRole != null) {
                member.removeRole(currentRole)
            }

            member.addRole(Snowflake(nextRole.id))
            manageNickname(member)

            response.respond {
                embed {
                    title = "Role ${if (promote) "Promotion" else "Demotion"}"
                    description =
                        "${member.mention} Has Been ${if (promote) "Promoted" else "Demoted"} To <@&${nextRole.id}> In ${group.name}"
                    color = Color(0x00FF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }

            val cRoles = JimbotStorage.clansList
            val clanRole = member.roleIds.mapNotNull { id ->
                cRoles.firstOrNull { it.trackedIds.mainRole == id.value }
            }.singleOrNull()

            val stfLns = roleAliasMap["stfLns"]!!
            val staffRole = clanRole?.trackedIds?.staffRole

            if (clanRole != null && staffRole != null) {
                val isTopLeadership = nextRoleIndex <= group.roles.size - 2
                if (isTopLeadership) {
                    member.addRole(Snowflake(stfLns.id))
                    member.addRole(Snowflake(staffRole))
                } else {
                    member.removeRole(Snowflake(stfLns.id))
                    member.removeRole(Snowflake(staffRole))
                }
            }
        }

        manageRoleGroupSeparators(member, group)
        return
    }

    response.respond {
        embed {
            title = "Programming Error: Group Not Found"
            description =
                "Contact Tech Lead. Timestamp : <t:${LocalDateTime.now().toEpochSecond(ZoneOffset.UTC) / 1000}:F>"
            color = Color(0xFF0000)
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

fun parseColor(hex: String): Color {
    return hex.removePrefix("#").let {
        if (it.length != 6) Color(0xFFFFFF)
        else Color(it.toInt(16))
    }
}

class InsensitiveLikeOp(expr1: Expression<*>, expr2: Expression<*>) : ComparisonOp(expr1, expr2, "ILIKE")

infix fun <T : String?> ExpressionWithColumnType<T>.iLike(pattern: String): Op<Boolean> =
    InsensitiveLikeOp(this, stringParam(pattern))

@JvmName("entityIdILike")
infix fun <T : EntityID<String>?> ExpressionWithColumnType<T>.iLike(pattern: String): Op<Boolean> =
    InsensitiveLikeOp(this, stringParam(pattern))

fun Float.roundTo(decimals: Int): Float {
    val factor = 10f.pow(decimals)
    return round(this * factor) / factor
}

suspend fun <K,V> distributeMessage(response: DeferredMessageInteractionResponseBehavior, data: Map<K,V>, builder: MessageBuilder.(K, V) -> Unit): MessageInteractionResponse {
	val resp = response.respond {
		data.entries.firstOrNull()?.let{
			builder(it.key, it.value)
		}
	}
	data.entries.drop(1).forEach{
		resp.createPublicFollowup {
			builder(it.key, it.value)
		}
	}
	return resp
}

suspend fun <K,V> ActionInteractionCreateEvent.distributeMessage(data: Map<K,V>, builder: MessageBuilder.(K, V) -> Unit): MessageInteractionResponse {
	val response = interaction.deferPublicResponse()
	return distributeMessage(response, data, builder)
}

fun ULong.asSnowflake(): Snowflake = Snowflake(this)