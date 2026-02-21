package com.jimmy

import com.jimmy.database.*
import com.jimmy.database.ServerLogType.*
import com.lycoon.clashapi.core.ClashAPI
import com.lycoon.clashapi.core.exceptions.NotFoundException
import com.lycoon.clashapi.models.player.Player
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.ForumChannel
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.guild.MemberJoinEvent
import dev.kord.core.event.guild.MemberLeaveEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.rest.NamedFile
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.create.UserMessageCreateBuilder
import dev.kord.rest.builder.message.embed
import io.ktor.client.request.forms.*
import io.ktor.utils.io.*
import org.koin.java.KoinJavaComponent.get
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Instant

private val log = JimLogger.getLogger(object {}.javaClass.enclosingClass)

suspend fun MemberJoinEvent.memberJoinHandler(){
    val userService: UserService by inject(UserService::class.java)
    val serverLogService: ServerLogService by inject(ServerLogService::class.java)

    val _ = userService.addUserSafe(UserDTO(member.id.value, member.username))

    val logs = serverLogService.getServerLogsByUserId(member.id.value)

    if (logs.isNotEmpty()) {
        val latestExitLog = logs.filter { it.type == ServerLogType.SERVER_EXIT }.maxByOrNull { it.timestamp }

        if (latestExitLog != null) {
            val roleIds = latestExitLog.roles.map { Snowflake(it) }

            roleIds.forEach { roleId ->
                member.addRole(roleId)
//                try {
//                } catch (e: Exception) {
//                    log.error("Failed to add role $roleId to user ${member.id}: ${e.message}")
//                }
            }

            if (latestExitLog.nickname != null) {
                member.edit {
                    this.nickname = latestExitLog.nickname
                }
//                try {
//                    log.info("Restored nickname for user ${member.username} (${member.id}): ${latestExitLog.nickname}")
//                } catch (e: Exception) {
//                    log.error("Failed to set nickname ${latestExitLog.nickname} for user ${member.id}: ${e.message}")
//                }
            }

            val _ = serverLogService.logUserServerJoin(member.id.value)

            log.info("Restored roles for user ${member.username} (${member.id}): ${latestExitLog.roles}")

            val landChan = member.guild.getChannel(Snowflake(channelsList["landing"]!!)) as TextChannel
            landChan.createMessage { content = member.mention }
            landChan.createEmbed {
                title = "**Welcome Back To $SERVER_NAME_WITH_EMOJI**"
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
    landChan.createMessage { content = member.mention }
    landChan.createEmbed {
        title = "**Welcome To $SERVER_NAME_WITH_EMOJI**"
        color = getRandomColor()
        description = injectEmoji(WELCOME_MESSAGE)
    }
}

suspend fun MemberLeaveEvent.memberLeaveHandler(serverLogService: ServerLogService = get(ServerLogService::class.java)) {
    var roles: List<ULong>? = null
    var nickname: String? = null

    old?.let{
        roles = it.roleIds.map {rl -> rl.value }
        it.nickname?.let{nn -> nickname = nn}
    }

    val _ = serverLogService.logUserServerExit(
        userId = user.id.value,
        roles = roles ?: emptyList(),
        nickname = nickname,
    )
}

@Suppress("D")
suspend fun ModalSubmitInteractionCreateEvent.processNewEntryPost(){
    var ts = Clock.System.now()
    val pTag = interaction.textInputs[ModalIds.NEW_ENTRY_POST.tInputIds[0]]!!.value!!.withPrefix("#")
    val age = interaction.textInputs[ModalIds.NEW_ENTRY_POST.tInputIds[1]]!!.value!!
    val country = interaction.textInputs[ModalIds.NEW_ENTRY_POST.tInputIds[2]]!!.value!!

    val response = interaction.deferEphemeralResponse()
    try {
        val ss1Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[3]]?.valueIds[0] ?: throw Exception("Screenshot 1 Not Found")
        val ss1 = interaction.resolvedObjects?.attachments!![ss1Id].takeIf { it?.isImage == true } ?: throw Exception("Screenshot 1 Is Either Not An Image Or Not Found")

        val ss2Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[4]]?.valueIds[0] ?: throw Exception("Screenshot 2 Not Found")
        val ss2 = interaction.resolvedObjects?.attachments!![ss2Id].takeIf { it?.isImage == true } ?: throw Exception("Screenshot 2 Is Either Not An Image Or Not Found")

        val ss3Id = interaction.fileUploads[ModalIds.NEW_ENTRY_POST.tInputIds[5]]?.valueIds[0] ?: throw Exception("Screenshot 3 Not Found")
        val ss3 = interaction.resolvedObjects?.attachments!![ss3Id].takeIf { it?.isImage == true } ?: throw Exception("Screenshot 3 Is Either Not An Image Or Not Found")

        val clashApi: ClashAPI by inject(ClashAPI::class.java)
        val jimbot: Kord by inject(Kord::class.java)
        val player = clashApi.getPlayer(pTag)
        val entryChannel = jimbot.getGuild(GUILD_ID).getChannelOfOrNull<ForumChannel>(Snowflake(channelsList["entry"]!!)) ?: throw Exception("Entry Channel Not Found")

//        val response: String
//        HttpClient(CIO).use {
//            response = it.get(getChocolateLink(player.tag)).bodyAsText()
//        }
//        val ccr = parseChocolatePage(player.clan?.name,response)

        val (reqsMet,reqsEmbedDesc) = playerReqsCheck(player)

        val member = interaction.user.asMember(GUILD_ID)
        val isNew = member.roleIds.contains(Snowflake(roleAliasMap["member"]!!.id))
        val newOrRe = if(isNew) "new" else "reApp"
        val channel = entryChannel.startPublicThread("${member.username} | ${player.tag} | ${player.name}"){
            reason = "New Entry Post For ${member.mention}"
            applyTag(Snowflake(tagList[newOrRe]!!))
            if(!reqsMet) applyTag(Snowflake(tagList["miss"]!!))
//            if(ccr.banList.isNotEmpty()) applyTag(Snowflake(tagList["banHis"]!!))
//            if(ccr.susListClans.isNotEmpty()) applyTag(Snowflake(tagList["susHis"]!!))
            message {
                content = member.mention
                embed {
                    title = "${if(isNew) "New Entry" else "Re Apply"} Post"
                    field { value = "**Tag :** ${getPlayerTagWithLink(player)}" }
                    field { value = "**Age :** $age" }
                    field { value = "**Country :** $country" }
                }
                embed {
                    title = "Screenshot Of In Game Profile Tab"
                    image = ss1.url
                }
                embed {
                    title = "Screenshot Of War Base Screen"
                    image = ss2.url
                }
                embed {
                    title = "Screenshot Of War Base Selection Screen"
                    image = ss3.url
                }
            }
        }
        val msg = channel.createMessage {
                embed {
                    title = "${emojiMap["sloading"]} Varifying Information"
                    color = Color(0x123123)
                    description = "Your Information Is Being Varified, Please Be Patient."
                    field { value = "-# This Message Will Be Automatically Deleted In Response To The Varification Results Arrival." }
                    timestamp = ts
                }
        }

        ts = Clock.System.now()
        channel.createMessage {
            content = roleAliasMap["gate"]!!.mention
            embed {
                title = "${emojiMap["check"]} **Process Started** ${emojiMap["check"]}"
                color = Color(0x20A4F3)
                description = "* ${member.mention} Your Entry Process Has Started.\n" +
                        "> * ${roleAliasMap["gate"]!!.mention} Will Verify The Following Information And Contact You.\n" +
                        "> * Please Wait Patiently In The Meantime.\n" +
                        "> * If You Have Any Questions Ask Here."
                timestamp = ts
            } // Process Started

            logEmbeds(member.id.value)
            playerEmbeds(player, ChocolateClashResult(),ts)

            embed {
                title = "${emojiMap["modhex"]} **Requirements Check ${if(reqsMet) "Passed" else "Failed"}** ${emojiMap["modhex"]}"
                color = Color(0x9B7EDE)
                description = reqsEmbedDesc
                timestamp = ts
            } // Reqs Check

            if(!reqsMet) {
                embed {
                    title = "${emojiMap["stop"]} **Process Paused** ${emojiMap["stop"]}"
                    color = Color(0XFDE74C)
                    description = "${member.mention} $FAILED_REQ_MESSAGE"
                    timestamp = ts
                } // Missing Reqs
            }
        }
        msg.delete()
        response.respond { content = "Your Entry Post Has Been Submitted Successfully." }
    } catch (e: Exception) {
        log.error("Failed to process new entry post : ${e.stackTraceToString()}")
        interaction.respondEphemeral {
            embed{
                title = if(e is NotFoundException) "Player With Tag : $pTag Not Found" else e.message
                color = getRandomColor()
                description = "An Error Has Occurred, Please Try Again."//injectEmoji(ENTRY_POST_DELETE_MESSAGE)
                timestamp = Clock.System.now()
            }
        }
    }
}

suspend fun UserMessageCreateBuilder.logEmbeds(id: ULong){
    val sls: ServerLogService by inject(ServerLogService::class.java)
    val allLogs = sls.getServerLogsByUserId(id).groupBy{it.type}
    val joinLogs = allLogs[JOIN] ?: emptyList()
    val exitLogs = allLogs[EXIT] ?: emptyList()
    val serverJoinLogs = allLogs[SERVER_JOIN] ?: emptyList()
    val serverExitLogs = allLogs[SERVER_EXIT] ?: emptyList()

    embed{
        title = "${emojiMap["serverjoin"]} **Server Join Logs** ${emojiMap["serverjoin"]}"
        color = Color(0xAAFF5E)
        field {
            name = "Time(s)"
            value = serverJoinLogs.map { it.timestamp }.joinToString("\n") { "<t:${it.toEpochSecond()}:F>" }
        }
    } // Server Join Log

    if(joinLogs.isNotEmpty()){
        embed{
            title = "${emojiMap["join"]} **Join Logs** ${emojiMap["join"]}"
            color = Color(0xC2FF8C)
            joinLogs.forEachIndexed { i,log ->
                field {
                    name = "${i+1}. ${log.notes}"
                    value = "Authorized By : <@${log.authorizerId}>\n" +
                            "Clan : ${log.notes}\n" +
                            "Time : <t:${log.timestamp.toEpochSecond()}:F>\n"
                }
            }
        } // Join Log
    }

    if(serverExitLogs.isNotEmpty()){
        embed{
            title = "${emojiMap["serverexit"]} **Server Exit Logs** ${emojiMap["serverexit"]}"
            color = Color(0xFF5353)
            field {
                name = "Time(s)"
                value = serverExitLogs.map { it.timestamp }.joinToString("\n")  { "<t:${it.toEpochSecond()}:F>" }
            }
        } // Server Exit Log
    }

    if(exitLogs.isNotEmpty()){
        embed{
            title = "${emojiMap["exit"]} **Exit Logs** ${emojiMap["exit"]}"
            color = Color(0xFF8A8A)
            exitLogs.forEachIndexed { i,log ->
                field {
                    name = "${i+1}."
                    value = "Authorized By : <@${log.authorizerId}>\n" +
                            "Reason : ${log.notes}\n" +
                            "Time : <t:${log.timestamp.toEpochSecond()}:F>\n"
                }
            }
        } // Exit Log
    }
}

/*suspend fun stRmRoleCommand(msg: Message, add: Boolean = true) {
    val params = paramExtract(if(add) CommandType.StRole else CommandType.RmRole, msg) ?: return
    val role = Snowflake(params[ArgumentType.Role] as ULong)
    getMemberWithCallback(msg,params[ArgumentType.User] as ULong){ member ->
        if(add) member.addRole(role)
        else member.removeRole(role)

        manageNickname(member)
        msg.channel.createEmbed {
            title = "${if(add) "Add" else "Remove"} Role"
            description = "Role <@&${role.value}> ${if(add) "Assigned To" else "Removed From"} ${member.mention}"
            timestamp = Clock.System.now()
            authorFooter(msg)
        }
    }
}*/

suspend fun getMemberWithCallback(msg: Message, user: ULong, callback: suspend (member: Member) -> Unit){
    val member = msg.getGuild().getMemberOrNull(Snowflake(user))
    member?.let{ mem ->
        callback(mem)
        return
    }
    createErrorEmbed(msg,JimbotError.UserNotFound,"User With Id : $user Not Found")
}

suspend fun addRmRoles(add: Boolean, member: Member, vararg roles: Snowflake){
    if(add) roles.forEach { member.addRole(it) }
    else roles.forEach { member.removeRole(it) }
    manageNickname(member)
}

fun MessageBuilder.playerEmbeds(player: Player, ccResult: ChocolateClashResult, time: Instant = Clock.System.now()){

    embed {
        title = "${emojiMap["memberhex"]} **${player.name}'s Profile** ${emojiMap["memberhex"]}"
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
        title = "${emojiMap["devhex"]} **Chocolate Clash Status** ${emojiMap["devhex"]}"
        color = when{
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
                name = "${emojiMap["siren"]} Banned History ${emojiMap["siren"]}"
                value = ccResult.banList.joinToString("\n") { "`$it`" }
            }
        }

        if (ccResult.susListClans.isNotEmpty()) {
            dividerField()
            field {
                name = "${emojiMap["magnifying"]} Suspicious Clan History ${emojiMap["magnifying"]}"
                value = ccResult.susListClans.joinToString("\n") { "`$it`" }
            }
        }
        timestamp = time
    } // CC Status

    embed {
        title = "${emojiMap["adminhex"]} **Player Stats** ${emojiMap["adminhex"]}"
        color = Color(0xF8FFE5)
        field {
            inline = true
            name = "__**General Stats**__"
            value = "**${emojiMap["th${player.townHallLevel}"]} TH :** ${player.townHallLevel}${getTHSuperScript(player.townHallWeaponLevel)}\n" +
                    "**${emojiMap["xp"]} Exp :** ${player.expLevel}\n" +
                    "**${emojiMap["fullstar"]} Stars :** ${player.warStars}"
        }

        field {
            inline = true
            name = "__**Attacks**__"
            value = "**${emojiMap["trophy"]} Trophies :** ${player.trophies}\n" +
                    "**${emojiMap["cocfight"]} Attacks :** ${player.attackWins}\n" +
                    "**${emojiMap["cocshield"]} Defenses :** ${player.defenseWins}"
        }

        field {
            inline = true
            name = "__**Donations**__"
            value = "**${emojiMap["upvote"]} Donated:** ${player.donations}\n" +
                    "**${emojiMap["downvote"]} Received:** ${player.donationsReceived}"
        }
        timestamp = time
    } // Stats

    embed {
        title = "${emojiMap["viphex"]} **Achievements** ${emojiMap["viphex"]}"
        color = Color(0xF56476)
        field {
            name = "__**Total Donations**__"
            value = "**${emojiMap["donatetroops"]} Troops :** ${player.getAchievement("Friend in Need")}\n" +
                    "**${emojiMap["donatespells"]} Spells :** ${player.getAchievement("Sharing is caring")}\n" +
                    "**${emojiMap["icblimp"]} Sieges :** ${player.getAchievement("Siege Sharer")}\n"
        }
        field {
            inline = true
            name = "**Best Trophies ${emojiMap["legendtrophy"]}**"
            value = "${player.bestTrophies}"
        }
        field {
            inline = true
            name = "**Clan Games ${emojiMap["cgman"]}**"
            value = player.getAchievement("Games Champion")
        }
        field { inline = true }
        field {
            inline = true
            name = "**CG Raided ${emojiMap["raid"]}**"
            value = player.getAchievement("Aggressive Capitalism")
        }
        field {
            inline = true
            name = "**CG Donated ${emojiMap["cccurrency"]}**"
            value = " ${player.clanCapitalContributions}"
        }
        field { inline = true }
        timestamp = time
    } // Achievements
}

fun playerReqsCheck(player: Player): Pair<Boolean,String>{
    val troops = player.troops.filter { it.village.name == "HOME_VILLAGE" }

    val mustHave = listOf(
        player.townHallLevel >= REQUIRED_TOWNHALL_LEVEL,
        troops.first { it.name == "Goblin" }.level >= REQUIRED_GOBLIN_LEVEL,
        troops.first { it.name == "Balloon" }.level >= REQUIRED_BALLOON_LEVEL,
        troops.first { it.name == "Battle Blimp" }.level >= REQUIRED_BLIMP_LEVEL,
    )

    val anyNum = listOf(
        troops.first { it.name == "Dragon" }.level >= REQUIRED_DRAGON_LEVEL,
        troops.first { it.name == "Electro Dragon" }.level >= REQUIRED_EDRAG_LEVEL,
        troops.first { it.name == "Yeti" }.level >= REQUIRED_YETI_LEVEL,
        troops.first { it.name == "Valkyrie" }.level >= REQUIRED_VALKYRIE_LEVEL,
    )

    return (mustHave.all{it} && (anyNum.filter{it}.size >= 2)) to reqsInjection(player.townHallLevel,mustHave + anyNum)
}

suspend fun tempCommand(msg: Message) {
    msg.delete()
    msg.channel.createMessage {
        content = "test"
        embed{
            title = "Temp Test"
            description = "This is a temp test. press buttons to run the temp function. <a:Verify:1380113460288946207>"
            color = Color(0x00FF00)
            timestamp = Clock.System.now()
            authorFooter(msg)
            timestamp = Clock.System.now()
        }
        actionRow {
            interactionButton(ButtonStyle.Primary, ButtonIds.TempRun.name) {
                emoji = DiscordPartialEmoji(name = "✅")
            }
            interactionButton(ButtonStyle.Secondary, ButtonIds.TempDelete.name) {
                emoji = DiscordPartialEmoji(name = "❌")
            }
        }
    }

}

suspend fun tempRunner(msg: Message){
    println(msg.getAuthorAsMember().nickname)
//    val userService: UserService by inject(UserService::class.java)
//
//    log.debug("Testing UserService: $userService")
//    val id = userService.addUser(User(Random.nextULong(), "test user"))
//    log.info("Added test user with ID: $id")

//    log.debug("User by ID: ${userService.getUserById(3988706819288883499UL)}")

//    msg.getGuild().roles.collectLatest {role ->
//        log.debug("RoleInfo(${role.id}UL, \"${role.name}\")")
//    }

//    msg.channel.createEmbed {
//        title = "tes "
//        description = "test <a:Verify:1380113460288946207>"
//    }

//    msg.getGuild().emojis.collectLatest {emoji ->
//        log.debug("\"${emoji.name}\" to ${emoji.id}UL,")
//    }

//    val mem = msg.getGuild().getMember(Snowflake(1202670542973444116UL))
//    mem.edit {
//        roles?.add(Snowflake(roleAliasMap["th17"]!!.id))
//    }
//    mem.addRole(Snowflake(roleAliasMap["th17"]!!.id))
//    manageNickname(mem)

    val names = listOf("rules.png")
    val sentMessage = msg.channel.createMessage {
        names.forEach { name ->
            val inpS = Thread.currentThread().contextClassLoader.getResourceAsStream(name)?.readAllBytes()
            files.add(NamedFile(name, ChannelProvider{ ByteReadChannel(inpS!!) }))
        }
    }

    val imageUrls = sentMessage.attachments.zip(names).joinToString("\n\n"){ "${it.second} : ${it.first.url}" }
    println(imageUrls)
}
