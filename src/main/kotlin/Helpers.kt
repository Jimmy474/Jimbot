package com.jimmy

import com.jimmy.database.emojiMap
import com.lycoon.clashapi.models.player.Player
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.select.Elements
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant

fun getRandomColor(): Color = Color(Random.nextInt(0x1000000))
fun String.withPrefix(prefix: String) = if(startsWith(prefix)) this else "$prefix$this"

inline fun <reified E : Enum<E>> Enum.Companion.valueOfOrNull(name: String): E? =
    enumValues<E>().find { it.name.equals(name, ignoreCase = true) }

fun parseChocolatePage(clanName: String?,html: String): ChocolateClashResult {
    val doc = Jsoup.parse(html)

    val allTables = doc.getElementsByTag("table")
    val clanTable = findTableContainingValue(allTables,"Timestamp")?.firstElementChild()
    val banTable = findTableContainingValue(allTables,"Metadata")?.firstElementChild()

    val susListClans = mutableSetOf<String>()
    val banList = mutableListOf<String>()
    var ccn: String? = null

    if(clanTable != null){
        for ((i, child) in clanTable.children().withIndex()) {
            if(i == 0 || i == clanTable.childrenSize() - 1) continue
            if(clanName != null && child.child(2).text().contains(clanName)) ccn = child.child(2).text().substringAfter('(').substringBeforeLast(')')

            if(child.child(2).getElementsByAttribute("style").any { it.attribute("style")?.value?.contains("red") == true }){
                susListClans.add(child.child(2).text())
            }
        }
    }

    if(banTable != null){
        for ((i, child) in banTable.children().withIndex()) {
            if(i == 0) continue
            banList.add(child.child(1).text())
        }
    }

    return ChocolateClashResult(ccn,susListClans,banList)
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


fun getNextChangeTime(duration: Duration): String{
    val current = LocalDateTime.now()
    val next = current.plusSeconds(duration.absoluteValue.inWholeSeconds)
    return next.format(DateTimeFormatter.ofPattern("${if(next.dayOfMonth != current.dayOfMonth) "yyyy, MMM dd " else ""}HH:mm:ss"))
}

fun dateDiffSuffix(hasDuration: Boolean,start: Instant,end: Instant?): String{
    val current = Clock.System.now()

    return when{
        !hasDuration || current < start -> {
            "In ${getDurationString((current - start).absoluteValue)}"
        }
        end != null -> {
            val diffE = getDurationString((current - end).absoluteValue)
            if(current in start..end) "Ending $diffE"
            else "Ended $diffE Ago"
        }
        else -> ""
    }
}

fun getDurationString(d: Duration): String{
    return if(d.inWholeMinutes < 60){
        "${d.inWholeMinutes}M"
    }else if(d.inWholeHours < 24){
        "${d.inWholeHours}H ${d.inWholeMinutes % 60}M"
    }else if(d.inWholeDays < 31){
        "${d.inWholeDays}D ${d.inWholeHours % 24}H"
    }else{
        "Soon In Future"
    }
}

fun getTHSuperScript(level: Int): String{
    return when(level){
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
//        println(this@removeActionRows.data.components.value?.map { it.type })
//        this@removeActionRows.data.components.value?.indexOfFirst { it.type == ActionRow }?.let {
//            components?.removeAt(it)
//        }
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
        value = (0..7).joinToString("") { "${emojiMap["divider"]}" }
    }
}

fun getAccountCreationTimestamp(userId: Snowflake): Long = ((userId.value shr 22).toLong() + 1420070400000L) / 1000

suspend fun getTopRole(member: Member): String =
    member.roleBehaviors.map { it.asRole() }.filterNot { it.name.matches("--------[a-zA-Z0-9 ]+--------".toRegex()) }.maxByOrNull { it.rawPosition }?.mention ?: "Unknown"

fun getMessageLink(guildId: ULong, msg: Message): String = "https://discord.com/channels/$guildId/${msg.channelId.value}/${msg.id.value}"

suspend fun createErrorEmbed(msg: Message, error: JimbotError, context: String? = null) {
    val exception = JimbotException(error, context)
    msg.channel.createEmbed {
        title = "${emojiMap["redcross"]} ${error.name} Error ${emojiMap["redcross"]}"
        color = Color(0xFF0000)
        field {
            name = "Error Description"
            value = exception.toString()
        }
        timestamp = Clock.System.now()
        authorFooter(msg)
    }
}

/*suspend fun paramExtract(cmd: SubCommandType, msg: Message): Map<ArgumentType, Any>? {
    val command = commands.firstOrNull { it.command == cmd } ?: run {
        createErrorEmbed(msg, JimbotError.CommandNotFound, "${cmd.name} Not Found")
        return null
    }

    val commandPrefix = command.getCommand()
    val content = msg.content

    val inputParts = content.removePrefix(commandPrefix).trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    val requiredArgs = command.arguments.filter { !it.optional }
    if (inputParts.size < requiredArgs.size) {
        val missingArg = requiredArgs[inputParts.size]
        createErrorEmbed(msg, JimbotError.MissingArgument, "Missing Required Argument: ${missingArg.type.name}")
        return null
    }

    val result = mutableMapOf<ArgumentType, Any>()

    command.arguments.forEachIndexed { index, arg ->
        val argValue = if (index < inputParts.size) inputParts[index] else null

        if (argValue == null && !arg.optional) {
            createErrorEmbed(msg, JimbotError.MissingArgument, "Missing Required Argument: ${arg.type.name}")
            return null
        }

        if (argValue == null && arg.optional) {
            val defaultValue = when (arg.type) {
                ArgumentType.User -> msg.getAuthorAsMember().id.value
                ArgumentType.Command -> "*"
                ArgumentType.Count -> 1
                ArgumentType.Bool -> "n"
                else -> null
            }

            if (defaultValue != null) {
                result[arg.type] = defaultValue
            }
            return@forEachIndexed
        }

        when (arg.type) {
            ArgumentType.User -> {
                val id = argValue!!.trim().removePrefix("<@").removeSuffix(">").toULongOrNull()
                if(id == null){
                    createErrorEmbed(msg, JimbotError.InvalidUser, "Invalid User: $argValue")
                    return null
                }
                result[arg.type] = id
            }
            ArgumentType.Role -> {
                val id = argValue!!.trim().removePrefix("<@&").removeSuffix(">").toULongOrNull()
                if(id == null){
                    createErrorEmbed(msg, JimbotError.InvalidRole, "Invalid Role: $argValue")
                    return null
                }
                result[arg.type] = id
            }
            ArgumentType.Timestamp -> {
                val timestamp = argValue!!.toLongOrNull()
                if (timestamp == null) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Timestamp: $argValue")
                    return null
                }
                result[arg.type] = timestamp
            }
            ArgumentType.Clan -> {
                if (!arg.type.exs.contains(argValue!!.uppercase())) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Clan: $argValue. Must be one of: ${arg.type.exs.joinToString(", ")}")
                    return null
                }
                result[arg.type] = argValue.uppercase()
            }
            ArgumentType.Command -> {
                if (argValue != "*" && commands.none { it.command.name.equals(argValue!!, ignoreCase = true) }) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Command: $argValue")
                    return null
                }
                result[arg.type] = argValue!!
            }
            ArgumentType.Bool -> {
                if (!arg.type.exs.contains(argValue!!)) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Boolean: $argValue. Must be one of: ${arg.type.exs.joinToString(", ")}")
                    return null
                }
                result[arg.type] = argValue in listOf("y","Y","1")
            }
            ArgumentType.Count -> {
                val count = argValue!!.toIntOrNull()
                if (count == null || count < 1 || count > 5) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Count: $argValue. Must be a number between 1 and 5")
                    return null
                }
                result[arg.type] = count
            }
            ArgumentType.PlayerTag -> {
                if (!argValue!!.startsWith("#") || !argValue.substring(1).all { it.isLetterOrDigit() }) {
                    createErrorEmbed(msg, JimbotError.InvalidArgument, "Invalid Player Tag: $argValue. Must start with # followed by alphanumeric characters")
                    return null
                }
                result[arg.type] = argValue
            }
        }
    }

    return result
}*/

suspend fun manageNickname(member: Member){
    var nick = (member.nickname ?: member.username).replace(Regex("^[a-zA-Z0-9]* ~ "), "")

    val prefixedRoleIds = rolesList
        .filter { it.prefix != null }
        .map { Snowflake(it.id) }
        .toSet()

    val relevantRoles = member.guild.getMember(member.id).roleBehaviors
        .map{ it.asRole() }
        .filter { it.id in prefixedRoleIds }
        .sortedByDescending { it.rawPosition }

    if (relevantRoles.isNotEmpty()) {
        val highestRole = relevantRoles.first()
        val newPrefix = rolesList.firstOrNull{ it.id == highestRole.id.value }?.prefix ?: ""
        nick = "$newPrefix ~ $nick"
    }

    member.edit {
        nickname = nick
    }
}

suspend fun manageApprovedNickname(member: Member,player: Player){
    member.edit {
        nickname = "TH${player.townHallLevel} ~ ${player.name}"
    }
}

suspend fun manageMissingNickname(member: Member,player: Player){
    member.edit {
        nickname = "Miss ~ ${player.name}"
    }
}

suspend fun manageRoleGroupSeparators(member: Member, group: RoleGroup){
    val roleIds = member.guild.getMember(member.id).roleIds
    val relevantRoles = roleIds
        .filter { rid -> group.roles.any { it.id == rid.value } }
        .mapNotNull { roleId -> member.guild.getRoleOrNull(roleId) }

    if(relevantRoles.isNotEmpty() && Snowflake(group.separator.id) !in roleIds) member.addRole(Snowflake(group.separator.id))
    if(relevantRoles.isEmpty() && Snowflake(group.separator.id) in roleIds) member.removeRole(Snowflake(group.separator.id))
}

suspend fun manageRoleGroupSeparators(member: Member, groupName: String) {
    val group = JimbotStorage.roleGroups.firstOrNull { it.name == groupName } ?: return
    manageRoleGroupSeparators(member, group)
}

suspend fun updateMemberRoleGroup(member: Member, roleAlias: String?, groupName: String, skipRename: Boolean = false) {
    val group = JimbotStorage.roleGroups.firstOrNull { it.name == groupName } ?: return

    val expectedRole = roleAlias?.let{
        group.roles.find { roleInfo ->
            roleInfo.name.equals(roleAlias, ignoreCase = true) || roleInfo.aliases.any { it.equals(roleAlias, ignoreCase = true) }
        } ?: return
    }


    val memberRoleIds = member.roleIds.toMutableSet()

    for (role in group.roles) {
        if (role.id == expectedRole?.id) {
            if (!memberRoleIds.contains(Snowflake(role.id))) {
                member.addRole(Snowflake(role.id))
                memberRoleIds.add(Snowflake(role.id))
            }
        }else {
            if (memberRoleIds.contains(Snowflake(role.id))) {
                member.removeRole(Snowflake(role.id))
                memberRoleIds.remove(Snowflake(role.id))
            }
        }
    }

    if(memberRoleIds.any { it.value in group.roles.map { it.id } }) {
        if(!memberRoleIds.contains(Snowflake(group.separator.id))) member.addRole(Snowflake(group.separator.id))
    }else{
        if(memberRoleIds.contains(Snowflake(group.separator.id))) member.removeRole(Snowflake(group.separator.id))
    }
    if(!skipRename) manageNickname(member)
}

suspend fun manageClanRoles(member: Member,roleAliases: List<String>){
    val group = JimbotStorage.roleGroups.firstOrNull { it.name == "Clan" } ?: return

    val relevantRoleIds = member.roleIds.filter { roleId -> group.roles.any { it.id == roleId.value } }.toMutableSet()
    group.roles.forEach { role ->
        if(role.aliases.any { it in roleAliases }) {
            member.addRole(Snowflake(role.id))
            relevantRoleIds.add(Snowflake(role.id))
        }else{
            member.removeRole(Snowflake(role.id))
            relevantRoleIds.remove(Snowflake(role.id))
        }
    }

    if(relevantRoleIds.any { it.value in group.roles.map { it.id } }) {
        member.addRole(Snowflake(group.separator.id))
    }else{
        member.removeRole(Snowflake(group.separator.id))
    }
}

suspend fun manageClanNicknames(member: Member, players: List<Player>) {
    val seenClanTags = mutableSetOf<String>()

    val validPlayers = players.filter { player ->
        player.clan?.tag != null && JimbotStorage.clansMap.values.any {
            it.tag.equals(
                player.clan?.tag,
                ignoreCase = true
            )
        }
    }
    val clanPrefixList = mutableListOf<String>()
    val playerSuffixList = mutableListOf<String>()

    for (player in validPlayers) {
        val clanTag = player.clan?.tag?.uppercase()
        val clanKey = JimbotStorage.clansMap.entries.find { it.value.tag.uppercase() == clanTag }?.key

        if (clanKey != null) {
            if (clanTag !in seenClanTags) {
                seenClanTags.add(clanTag!!)
                clanPrefixList += clanKey
            }
            playerSuffixList += player.name
        }
    }
    var prefixList = clanPrefixList
    var nickname = buildNickname(prefixList, playerSuffixList)

    while (nickname.length > 32 && prefixList.isNotEmpty() && playerSuffixList.isNotEmpty()) {
        val usedClans =
            validPlayers.filter { it.name in playerSuffixList }.mapNotNull { it.clan?.tag?.uppercase() }.toSet()
        prefixList = prefixList.filter { JimbotStorage.clansMap[it]?.tag?.uppercase() in usedClans }.toMutableList()

        nickname = buildNickname(prefixList, playerSuffixList)
    }

    println("Final nickname: $nickname")

    member.edit {
        this.nickname = nickname
    }
}

private fun buildNickname(prefixList: List<String>, suffixList: List<String>): String {
    val prefix = prefixList.joinToString("/") { it.uppercase() }
    val suffix = suffixList.joinToString("/") { it }
    return if (prefix.isNotEmpty() && suffix.isNotEmpty())
        "$prefix ~ $suffix"
    else
        (prefix + suffix).take(32)
}



suspend fun GuildChatInputCommandInteractionCreateEvent.hierarchyUpdate(member: Member, group: String, promote: Boolean) {
    JimbotStorage.roleGroups.firstOrNull { it.name == group }?.let { group ->
        val roleIds = member.roleIds.toMutableList()
        val currentRole = roleIds.firstOrNull { roleId -> group.roles.any { it.id == roleId.value } }

        if (currentRole == null && !promote) {
            interaction.respondPublic {
                embed{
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
            interaction.respondPublic {
                embed{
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
            interaction.respondPublic {
                embed{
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

            interaction.respondPublic {
                embed{
                    title = "Role ${if (promote) "Promotion" else "Demotion"}"
                    description = "${member.mention} Has Been ${if (promote) "Promoted" else "Demoted"} To <@&${nextRole.id}> In ${group.name}"
                    color = Color(0x00FF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }

            val cRoles = rolesList.filter { it.aliases.any { alias -> alias in listOf("lc","bk","ll") } }
            val clanRole = member.roleIds.mapNotNull { id ->
                cRoles.firstOrNull { it.id == id.value }
            }.singleOrNull()

            val stfLns = rolesList.firstOrNull { it.aliases.contains("stfLns") }
            val staffRole = clanRole?.let {
                rolesList.firstOrNull { rl -> rl.aliases.contains("${it.aliases[0]}s") }
            }

            if (clanRole != null && stfLns != null && staffRole != null) {
                val isTopLeadership = nextRoleIndex <= group.roles.size - 2
                if(isTopLeadership){
                    member.addRole(Snowflake(stfLns.id))
                    member.addRole(Snowflake(staffRole.id))
                }else{
                    member.removeRole(Snowflake(stfLns.id))
                    member.removeRole(Snowflake(staffRole.id))
                }
            }
        }

        manageRoleGroupSeparators(member, group)
        return
    }

    interaction.respondPublic {
        embed{
            title = "Programming Error: Group Not Found"
            description = "Contact Tech Lead. Timestamp : <t:${LocalDateTime.now().toEpochSecond(ZoneOffset.UTC) / 1000}:F>"
            color = Color(0xFF0000)
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

fun parseColor(hex: String): Color {
    return hex.removePrefix("#").let{
        if(it.length != 6) Color(0xFFFFFF)
        else Color(it.toInt(16))
    }
}

/*
suspend fun hierarchyUpdate(message: Message, member: Member, group: String, promote: Boolean){
    println("here 1")
    val roleIds = member.roleIds.toMutableList()

    roleGroups.firstOrNull{ it.name == group }?.let{ group ->
        println("here 2")
        val currentRole = roleIds.firstOrNull { roleId -> group.roles.any { it.id == roleId.value } }
        if(currentRole == null && !promote){
            message.channel.createEmbed {
                title = "Unable To Demote"
                description = "${member.mention} Does Not Have A Role From ${group.name} Group"
                color = Color(0xFF0000)
                authorFooter(message)
            }
            return
        }

        val nextRoleIndex = currentRole?.let{ group.roles.indexOfFirst { rls -> rls.id == it.value } + if(promote) -1 else 1 } ?: (group.roles.size - 1)

        println("here 3")
        if(promote && nextRoleIndex < 0){
            println("here 3.1")
            message.channel.createEmbed {
                title = "Unable To Promote"
                description = "${member.mention} Is Already Having The Highest Rank From ${group.name} Group"
                color = Color(0xFFFF00)
                authorFooter(message)
            }
        }else if(!promote && nextRoleIndex > group.roles.size - 1){
            println("here 3.2")
            member.removeRole(currentRole!!)
            roleIds.remove(currentRole)
            manageNickname(member, roleIds.toSet())
            message.channel.createEmbed {
                title = "Demoted Out Of Leadership"
                description = "${member.mention} Is No Longer In The ${group.name} Group."
                color = Color(0xFFFF00)
                authorFooter(message)
            }
        }else{
            println("here 3.3")
            val nextRole = group.roles[nextRoleIndex]
            println("nextRole: $nextRole")
            if(currentRole != null){
                println("here 3.3.1 : $currentRole -> $nextRole")
                member.removeRole(currentRole)
                roleIds.remove(currentRole)
            }
            println(member.roleIds)
            member.addRole(Snowflake(nextRole.id))
            println(member.roleIds)
            roleIds.add(Snowflake(nextRole.id))
            manageNickname(member, roleIds.toSet())
            message.channel.createEmbed {   
                title = "Role ${if(promote) "Promotion" else "Demotion"}"
                description = "${member.mention} Has Been ${if(promote) "Promoted" else "Demoted"} To <@&${nextRole.id}> In The ${group.name} Group."
                color = Color(0x00FF00)
                authorFooter(message)
            }
        }
        manageRoleGroupSeparators(member, group, roleIds)

        return
    }

    println("Group Not Found: $group")
    message.channel.createEmbed {
        title = "Programming Error: Group Not Found"
        description = "Contact Tech Lead For More Details. Timestamp : <t:${LocalDateTime.now().toEpochSecond(ZoneOffset.UTC) / 1000}:F>"
        color = Color(0xFF0000)
        authorFooter(message)
    }
}*/
