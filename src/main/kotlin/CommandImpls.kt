package com.jimmy

import com.jimmy.classes.CheckPlayer
import com.jimmy.classes.ExitConfirmation
import com.jimmy.database.*
import com.lycoon.clashapi.core.ClashAPI
import dev.kord.common.Color
import dev.kord.common.entity.*
import dev.kord.core.Kord
import dev.kord.core.behavior.*
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Message
import dev.kord.core.entity.ReactionEmoji
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.rest.builder.channel.PermissionOverwriteBuilder
import dev.kord.rest.builder.channel.TextChannelCreateBuilder
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.allowedMentions
import dev.kord.rest.builder.message.embed
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val log = JimLogger.getLogger(object {}.javaClass.enclosingClass)

suspend fun GuildChatInputCommandInteractionCreateEvent.handleSlashCommands() {
    if (interaction.user.isBot) return
    val cmd = CommandType.entries.firstOrNull { it.n == interaction.command.rootName.lowercase() }
    cmd?.let{
        topCommands.firstOrNull { it.commandType == cmd }?.let{ command ->
            val valid = command.validators.map { it.validate() }.all { it }
            if(!valid) return
        }
        when(cmd){
            CommandType.Help -> handleHelpSubCommands()
            CommandType.Recruitment -> handleEntrySubCommands()
            CommandType.Leadership -> handleLeadershipSubCommands()
            CommandType.Clan -> handleClanSubCommands()
            CommandType.Player -> handlePlayerSubCommands()
            CommandType.Sync -> handleSyncSubCommands()
            CommandType.Management -> handleManagementSubCommands()
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleHelpSubCommands(){
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.ListAllCommands -> handleListAllCommand()
            SubCommandType.ListGroupsCommands -> handleListGroupCommand()
            SubCommandType.SubCommand -> handleSubCommandCommand()
            SubCommandType.LazyCwl -> handleLazyCwlCommand()
            SubCommandType.WhatIsFwa -> handleWhatIsFwaCommand()
            SubCommandType.Reqs -> handleReqsCommand()
            SubCommandType.Rules -> handleRulesCommand()
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleEntrySubCommands(){
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.Approve -> handleApproveCommand()
            SubCommandType.Restart -> handleRestartCommand()
            SubCommandType.Hello -> handleHelloCommand()
            SubCommandType.C -> handleChocolateCommand()
            SubCommandType.Wel -> handleWelCommand()
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleLeadershipSubCommands(){
    if (interaction.user.isBot) return
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.Promote -> handleProDeCommand()
            SubCommandType.Demote -> handleProDeCommand(false)
            SubCommandType.RsRole -> handleRsRoleCommand()
            SubCommandType.Staff -> handleStaffCommand()
            SubCommandType.UnStaff -> handleStaffCommand(false)
            SubCommandType.Gatekeeper -> handleGatekeeperCommand()
            SubCommandType.UnGatekeeper -> handleGatekeeperCommand(false)
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleClanSubCommands(){
    if (interaction.user.isBot) return
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.Exit -> handleExitCommand()
            SubCommandType.Enter -> handleClanRoleCommand()
            SubCommandType.ClanEmbeds -> handleClanEmbedsCommand()
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handlePlayerSubCommands(){
    if (interaction.user.isBot) return
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.THUp -> handleThUpDownCommand()
            SubCommandType.THDown -> handleThUpDownCommand(false)
            SubCommandType.Profile -> handleProfileCommand()
            SubCommandType.M1 -> handleM1Command()
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleSyncSubCommands(){
    if (interaction.user.isBot) return
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.SyncPost -> handleSyncCommand()
            SubCommandType.Rep -> handleRepCommand()
            SubCommandType.UnRep -> handleRepCommand(false)
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleManagementSubCommands(){
    if (interaction.user.isBot) return
    val sCmd = interaction.command as SubCommand
    val cmd = SubCommandType.entries.firstOrNull { it.n == sCmd.name.lowercase() }
    cmd?.let{
        if(!validate(cmd)) return
        when(cmd) {
            SubCommandType.NewClan -> handleNewClanCommand()
            else -> {}
        }
        return
    }

    interaction.respondEphemeral {
        embed { title = "Command Not Found Due To Technical Problems" }
    }
}

private suspend fun GuildChatInputCommandInteractionCreateEvent.validate(cmd: SubCommandType): Boolean {
    topCommands.firstOrNull { command -> command.commands.any { it.subCommandType == cmd } }?.commands?.firstOrNull { it.subCommandType == cmd }?.let { subCommand ->
        return subCommand.subValidators.map { it.validate() }.all { it }
    }
    return false
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleListGroupCommand(){
    val cmdString = interaction.command.strings[ArgumentType.Command.n]
    val cmd = topCommands.firstOrNull { it.commandType.n == cmdString?.lowercase() } ?: run{
        interaction.respondEphemeral { content = "Command Not Found" }
        return
    }
    interaction.respondPublic {
        groupCommandsListEmbed(cmd)
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleListAllCommand(){
    interaction.respondPublic {
        topCommands.forEach {cmd ->
            groupCommandsListEmbed(cmd)
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleSubCommandCommand(){
    var sCmd: String? = null
    for (type in CommandType.entries) {
        sCmd = interaction.command.strings[type.n]
        if(sCmd != null) break
    }

    if(sCmd == null){
        interaction.respondPublic { content = "Command Not Found" }
        return
    }

    val cmd = topCommands.firstOrNull { command -> command.commands.any{ it.subCommandType.n == sCmd.lowercase() } }?.commands?.firstOrNull { it.subCommandType.n == sCmd.lowercase() } ?: run{
        interaction.respondPublic { content = "Command Not Found" }
        return
    }

    interaction.respondPublic {
        embed {
            title = "📘 Help: `${cmd.getCommand()}`"
            color = Color(0x478500)
            description = cmd.description

            field {
                name = "**Syntax**"
                value = "`${cmd.syntax}`"
                inline = false
            }

            if (cmd.arguments.isNotEmpty()) {
                cmd.arguments.forEach { arg ->
                    val argType = arg.type
                    field {
                        name = "**${arg.name}** (${if (arg.optional) "Optional" else "Required"})"
                        value = """
                            ${emojiMap["bullet"]} Type: `${argType.name}`
                            ${emojiMap["bullet"]} Description: ${argType.description}
                            ${emojiMap["bullet"]} Example: `${argType.exs.joinToString("`, `")}`
                        """.trimIndent()
                        inline = false
                    }
                }
            }

            field {
                name = "${emojiMap["info"]} Notes"
                value = """
                    ${emojiMap["bullet"]} Parameters Marked With `[ ]` Are Optional.
                    ${emojiMap["bullet"]} Examples Are Provided For Valid Inputs.
                """.trimIndent()
            }

            timestamp = Clock.System.now()
            authorFooter()
        }
    }

}

context(mb: MessageBuilder, evt: GuildChatInputCommandInteractionCreateEvent)
fun groupCommandsListEmbed(cmd: JimbotCommand){
    mb.embed {
        title = "📘 Jimbot ${cmd.commandType} Commands"
        description = cmd.description
        color = Color(0x478500)
        cmd.commands.forEach { command ->
            field {
                name = "`/${command.subCommandType}`"
                value = command.description
            }
        }
        timestamp = Clock.System.now()
        authorFooter()
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleLazyCwlCommand() {
    interaction.respondPublic {
        embed {
            title = "${emojiMap["info"]} Lazy CWL Info"
            color = Color(0x478500)
            description = LAZY_CWL_MESSAGE
            image = "https://cdn.discordapp.com/attachments/1379787432500789288/1384226452999770143/cwlmedalschart.png?ex=6851a8d8&is=68505758&hm=17251c614f5c574b80302a8067464b5ba86b87683b268cf994767ae2d262b64a&"
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleReqsCommand() {
    interaction.respondPublic {
        embed {
            title = "Minimum Requirements To Join"
            description = reqsInjection(0)
            color = getRandomColor()
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleClanEmbedsCommand(){
    val cApi by inject<ClashAPI>(ClashAPI::class.java)

    interaction.respondPublic {
        JimbotStorage.clansList.entries.forEach { entry ->
            val ci = entry.value
            val clan = cApi.getClan(ci.tag)
            embed {
                title = "${ci.name} ~ ${ci.tag}"
                url = getCocClanLink(ci.tag)
                clan.badgeUrls.large?.let{ thumbnail { url = it } }
                color = Color(0x478500)
                description = CLAN_EMBED_MESSAGE
                field {
                    name = "${emojiMap["crown"]} __**Leader**__"
                    value = "<@${ci.leader.id}>"
                }
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleWhatIsFwaCommand(){
    interaction.respondPublic {
        embed {
            title = "${emojiMap["info"]} What Is FWA"
            color = Color(0x478500)
            thumbnail {url = "https://cdn.discordapp.com/attachments/1379787432500789288/1384231238306369578/fwa.png?ex=6851ad4c&is=68505bcc&hm=0cfbb0024a60c3e4571165881d22372a9c93099492b42154c1be7289865b5393&"}
            description = WHAT_IS_FWA_MESSAGE
            image = "https://cdn.discordapp.com/attachments/1379787432500789288/1384231238096912414/fwapoints.jpg?ex=6851ad4c&is=68505bcc&hm=fc94cfa10e11f0f33b206150c1700a81fe49739b6bfb5eaf289ba1408f2ccdc1&"
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleRulesCommand(){
    interaction.respondPublic {
        embed {
            title = "$SERVER_NAME_WITH_ANIME SERVER RULES"
            color = Color(0x478500)
            description = RULES_MESSAGE
            image = "https://cdn.discordapp.com/attachments/1379787432500789288/1384478185961291866/rules.png?ex=68529349&is=685141c9&hm=2327be9e0a69e63da0b3fd08e7114d11c1808aec90941fd2cc5122092b976d5b&"
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleHelloCommand() {
    val user = interaction.command.members[ArgumentType.User.n]
    val author = interaction.user
    interaction.respondPublic {
        embed {
            title = "Hello !"
            color = getRandomColor()
            description = "${author.mention}${if(user != null && user.id != author.id) " Is Saying Hello To You, ${user.mention}" else ""}"
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleRsRoleCommand() {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    mem.roleIds.forEach { id ->
        mem.removeRole(id)
    }
    manageNickname(mem)
    interaction.respondPublic {
        embed {
            title = "Reset Roles"
            color = Color(0x478500)
            description = "All Roles Removed From ${mem.mention}"
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleGatekeeperCommand(add: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    val rec = rolesList.firstOrNull { it.aliases.contains("recLns") } ?: return
    val gate = rolesList.firstOrNull { it.aliases.contains("gate") } ?: return

    addRmRoles(add, mem, Snowflake(rec.id), Snowflake(gate.id))
    interaction.respondPublic {
        embed {
            title = "Gatekeeper"
            description = "${mem.mention} Is ${if(!add) "No Longer" else "Now"} A Gatekeeper."
            color = if(!add) Color(0xFF0000) else Color(0x00FF00)
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleProDeCommand(promote: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    hierarchyUpdate(mem,"Leadership",promote)
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleWelCommand() {
//    val count = interaction.command.integers[ArgumentType.Count.n]?.toInt() ?: return

    val col = getRandomColor()
    val desc = injectEmoji(WELCOME_MESSAGE)
//    interaction.respondEphemeral { content = "$count Messages Will Be Sent" }
//    repeat(count){
        interaction.respondPublic {
            embed {
                title = "Welcome To $SERVER_NAME_WITH_EMOJI"
                description = desc
                color = col
                timestamp = Clock.System.now()
                authorFooter()
            }
            actionRow {
                interactionButton(ButtonStyle.Primary, ButtonIds.NewEntry.name){
                    emoji = DiscordPartialEmoji(name = ButtonIds.NewEntry.emoji)
                }
            }
        }
//        delay(1.seconds)
//    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleThUpDownCommand(up: Boolean = true) {
    val mem = interaction.command.members[ArgumentType.User.n] ?: return

    val roles = roleGroups.first { it.name == "TH" }.roles
    val current = roles.firstOrNull { Snowflake(it.id) in mem.roleIds }

    current?.let{
        val newRoleAlias = "th${ current.name.removePrefix("TH").toInt() + (if (up) 1 else -1) }"
        val newRole = roles.firstOrNull { it -> it.aliases.any { it == newRoleAlias } }
        newRole?.let{
            updateMemberRoleGroup(mem,newRoleAlias,"TH")
            interaction.respondPublic {
                embed {
                    title = "Town Hall Role Updated"
                    color = Color(0xB4EB34)
                    description = "Town Hall Role Updated For ${mem.mention}, New Role Is <@&${it.id}>"
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
            return
        }
        interaction.respondPublic {
            embed {
                title = "No Town Hall Role Found"
                color = Color(0xEB4934)
                description = "${mem.mention} Can't Go Below Town Hall TH13 Or Above TH18."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
        return
    }
    interaction.respondPublic {
        embed {
            title = "No Town Hall Role Found"
            color = Color(0xEB4934)
            description = "${mem.mention} Doesn't Have Any Town Hall Role. Either They Are Below Town Hall 13 Or Haven't Been Approved Yet."
            timestamp = Clock.System.now()
            authorFooter()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleProfileCommand() {
    val us by inject<UserService>(UserService::class.java)
    val cApi by inject<ClashAPI>(ClashAPI::class.java)

    val member = interaction.command.members[ArgumentType.User.n] ?: interaction.user
    val dbUser = us.getUserById(member.id.value)
    dbUser?.let{
        interaction.respondPublic {
            embed{
                title = "${emojiMap["memberhex"]} ${member.nickname ?: member.username}'s Profile ${emojiMap["memberhex"]}"
                color = Color(0x850322)
                member.avatar?.cdnUrl?.toUrl()?.let{ thumbnail { url = it } }
                field {
                    inline = true
                    name = "${emojiMap["bullet"]} **Top Role**"
                    value = "${emojiMap["arrowb"]} ${getTopRole(member)}"
                }
                field {
                    inline = true
                    name = "${emojiMap["bullet"]} **Username**"
                    value = "${emojiMap["arrowb"]} ${member.username}"
                }
                field {
                    inline = true
                    name = "${emojiMap["bullet"]} **User Id**"
                    value = "${emojiMap["arrowb"]} ${member.id.value}"
                }
                field {
                    inline = true
                    name = "${emojiMap["bullet"]} **Joined Server**"
                    value = emojiMap["arrowb"].toString() + (member.memberData.joinedAt?.epochSeconds?.let{"<t:$it:f>"} ?: "Unknown")
                }
                field {
                    inline = true
                    name = "${emojiMap["bullet"]} **Joined Discord**"
                    value = "${emojiMap["arrowb"]} <t:${getAccountCreationTimestamp(member.id)}:f>"
                }
                timestamp = Clock.System.now()
                authorFooter()
            }
            dbUser.tags.forEachIndexed { i, it ->
                val player = cApi.getPlayer(it)
                embed {
                    title = "**${i+1}.** ${emojiMap["th${player.townHallLevel}"]} ${player.name} ~ ${player.tag}"
                    url = getCocPlayerLink(player.tag)
                    color = Color(0x470422)
                    player.league?.iconUrls?.medium?.let{ thumbnail { url = it } }
                    field {
                        inline = true
                        name = "${emojiMap["bullet"]} **Clan**"
                        value = "${emojiMap["arrowb"]} ${getClanNameTagWithLink(player.clan)}"
                    }
                    field {
                        inline = true
                        name = "${emojiMap["bullet"]} **Role**"
                        value = emojiMap["arrowb"].toString() + (player.role?.name ?: "Not In Clan")
                    }
                    field {
                        inline = true
                        name = "${emojiMap["bullet"]} **CC**"
                        value = "${emojiMap["arrowb"]} ${getChocolateTagWithLink(player.tag,"Link")}"
                    }
                    field {
                        name = "${emojiMap["bullet"]} **Stats**"
                        value = "${emojiMap["arrowb"]} ${emojiMap["fullstar"]} : ${player.warStars}, " +
                                "${emojiMap["xp"]} : ${player.expLevel}, " +
                                "${emojiMap["cocfight"]} : ${player.attackWins}, " +
                                "${emojiMap["cocshield"]} : ${player.defenseWins}"
                    }
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleClanRoleCommand(){
    val us by inject<UserService>(UserService::class.java)
    val cApi by inject<ClashAPI>(ClashAPI::class.java)

    val member = interaction.command.members[ArgumentType.User.n] ?: return
    val dbUser = us.getUserById(member.id.value)
    dbUser?.let{

        if(dbUser.tags.isEmpty()){
            sendError("${emojiMap["bullet"]} Member Has No Linked Accounts.\n${emojiMap["bullet"]} Approve Member First To Link An Account.")
            return
        }

        val players = dbUser.tags.map { cApi.getPlayer(it) }
        val clans = JimbotStorage.clansList.entries.filter { entry -> entry.value.tag in players.mapNotNull{ it.clan?.tag } }.map { it.toPair() }

        if(clans.isEmpty()){
            sendError("${emojiMap["bullet"]} No Linked Account Of Player Is In Any Family Clan.")
            return
        }

        updateMemberRoleGroup(member,null,"New",true)
        manageClanRoles(member,clans.map{it.first})
        val _ = us.joinClanUser(dbUser.id)

        manageClanNicknames(member,players)

        val p2cList = players.mapNotNull { p ->
            val c = clans.firstOrNull{ it.second.tag == p.clan?.tag }?.second
            if (c != null)
                "[${p.name} ~ ${p.tag}](${getCocPlayerLink(p.tag)}) In [${c.name} ~ ${c.tag}](${getCocClanLink(c.tag)})"
            else null
        }.joinToString("\n")

        interaction.respondPublic {
            embed {
                title = "${emojiMap["confetti"]} Clan Roles Assigned ${emojiMap["confetti"]}"
                description = "${member.mention} Has Joined The Family Clan Successfully."
                color = Color(0x478500)
                field {
                    name = "Accounts In Clans"
                    value = p2cList
                }
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleSyncCommand(){
    val tm = interaction.command.integers[ArgumentType.Timestamp.n]

    val syncDetails = interaction.guild.getChannelOf<TextChannel>(SyncHelper.details)

    val syncMessage = syncDetails.createMessage {
        content = "<@&${roleAliasMap["llRep"]!!.id}>, <@&${roleAliasMap["lcRep"]!!.id}>, <@&${roleAliasMap["bkRep"]!!.id}>"
        allowedMentions{
            roles += Snowflake(roleAliasMap["llRep"]!!.id)
            roles += Snowflake(roleAliasMap["lcRep"]!!.id)
            roles += Snowflake(roleAliasMap["bkRep"]!!.id)
        }
        embed {
            title = "${emojiMap["ticking"]} Next Sync ${emojiMap["ticking"]}"
            color = Color(0x00FF00)
            field {
                name = "__**On**__"
                value = "<t:$tm:F>"
            }
            field {
                name = "__**Countdown**__"
                value = "<t:$tm:R>"
            }
            field {
                name = "__**Participation**__"
                value = "* Your Response Will Be Updated In Your Clan Specific Rep Talk Channel.\n" +
                        "* Responding Again Will Overwrite Your Previous Response.\n" +
                        "* Click A Button Below To Indicate Your Status For The Next War Sync.\n" +
                        "> * ✅ : You __**Will Be**__ Present At Sync Time And Start The Sync.\n" +
                        "> * ❌ : You __**Will Not Be**__ Present At Sync Time.\n" +
                        "> * ⚠️ : You __**Might Be**__ Present At Sync Time But Chances Are Low.\n" +
                        "> * ❔ : You __**Can Be**__ Present At Sync Time And Start The Sync If Needed To Otherwise Not.\n"
            }
            timestamp = Clock.System.now()
            authorFooter()
        }
        actionRow {
            interactionButton(ButtonStyle.Secondary, ButtonIds.SyncYes.name) { emoji = DiscordPartialEmoji(name = ButtonIds.SyncYes.emoji) }
            interactionButton(ButtonStyle.Secondary, ButtonIds.SyncNo.name) { emoji = DiscordPartialEmoji(name = ButtonIds.SyncNo.emoji) }
            interactionButton(ButtonStyle.Secondary, ButtonIds.SyncMight.name) { emoji = DiscordPartialEmoji(name = ButtonIds.SyncMight.emoji) }
            interactionButton(ButtonStyle.Secondary, ButtonIds.SyncCan.name) { emoji = DiscordPartialEmoji(name = ButtonIds.SyncCan.emoji) }
        }
    }

    JimbotStorage.syncMessageResponses[syncMessage.id] = listOf("ll","lc","bk").map {
        interaction.guild.getChannelOf<TextChannel>(Snowflake(channelsList["${it}Rep"]!!)).createEmbed {
            title = "${emojiMap["ticking"]} ${it.uppercase()} Sync Participation ${emojiMap["ticking"]}"
            description = "This Is Sync Participation Of ${it.uppercase()} Reps For Sync Post ${getMessageLink(interaction.guildId.value,syncMessage)}"
            color = Color(0x00FF00)
            field { name = ButtonIds.SyncYes.name }
            field { name = ButtonIds.SyncNo.name }
            field { name = ButtonIds.SyncMight.name }
            field { name = ButtonIds.SyncCan.name }
            timestamp = Clock.System.now()
            authorFooter()
        }
    }.map { SyncInfo(it) }.toSet()

    interaction.respondPublic {
        embed {
            title = "${emojiMap["ticking"]} Next Sync Post Created Successfully ${emojiMap["ticking"]}"
            timestamp = Clock.System.now()
            color = Color(0x00FF00)
            authorFooter()
        }
    }
    log.info("New Sync Message Created With ID: ${syncMessage.id}")
}

suspend fun ButtonInteractionCreateEvent.updateSyncResponse(id: ButtonIds){

    val ack = interaction.deferEphemeralResponse()

    val guild = interaction.message.getGuild()
    val mem = interaction.user.asMember(guild.id)

    val syncDetailsMsg = JimbotStorage.syncMessageResponses[interaction.message.id]
    syncDetailsMsg?.let { infoSet ->
        val repChannel = mem.roleIds.firstOrNull { it in SyncHelper.rolesToChannel.keys }?.let{ id -> SyncHelper.rolesToChannel[id]?.let{ guild.getChannelOfOrNull<TextChannel>(it) } }
        val syncInfo = infoSet.firstOrNull { it.msg.channel.asChannelOf<TextChannel>() == repChannel }
        syncInfo?.let{ si ->
            si.responses.firstNotNullOfOrNull { if(it.value.contains(mem.id)) it.value else null }?.remove(mem.id)
            si.responses[id]?.add(mem.id)
            si.msg.edit {
                val oldEmb = si.msg.embeds[0]
                embeds?.clear()
                embed {
                    title = oldEmb.title
                    description = oldEmb.description
                    color = oldEmb.color
                    timestamp = oldEmb.timestamp
                    si.responses.toList().sortedBy { it.first }.forEach { resp ->
                        field {
                            name = resp.first.n
                            value = resp.second.joinToString { "<@${it.value}>\n" }
                        }
                    }
                    footer{
                        icon = oldEmb.footer?.iconUrl
                        text = oldEmb.footer?.text ?: ""
                    }
                }
            }
            ack.respond { content = "Sync Response Updated." }
            return
        }
        ack.respond { content = "Sync Info Message In Rep Specific Channel Not Found." }
        return
    }

    ack.respond { content = "Sync Details Message Not Found" }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleExitCommand(){
    val user = interaction.command.users[ArgumentType.User.n] ?: return

    interaction.modal("Exit Confirmation", ModalIds.EXIT_CONFIRMATION.name){
        label("User"){
            userSelect(ModalIds.EXIT_CONFIRMATION.tInputIds[0]){
                placeholder = "Select The User To Exit..."
                defaultUsers += user.id
            }
        }
        label("Reason"){
            textInput(TextInputStyle.Paragraph,ModalIds.EXIT_CONFIRMATION.tInputIds[1]){
                placeholder = "Enter The Reason For This Users Exit..."
                required = true
            }
        }
    }
}

suspend fun ModalSubmitInteractionCreateEvent.processExitCommand(){

    val userId = interaction.userSelects[ModalIds.EXIT_CONFIRMATION.tInputIds[0]]!!.valueIds[0]
    val reason = interaction.textInputs[ModalIds.EXIT_CONFIRMATION.tInputIds[1]]!!.value!!

    val jimBot: Kord by inject(Kord::class.java)
    val us: UserService by inject(UserService::class.java)
    val clashApi: ClashAPI by inject(ClashAPI::class.java)

    val user = jimBot.getUser(userId)

    if(user == null){
        interaction.respondEphemeral {
            embed { title = "${emojiMap["redcross"]} User Id Is Invalid ${emojiMap["redcross"]}" }
        }
        return
    }

    val guildId = interaction.data.guildId.value!!
    val member = user.asMemberOrNull(guildId)

    val newMsg = interaction.channel.createMessage {
        embed {
            title = "${emojiMap["quesclaim"]} **Caution Exiting Player** ${emojiMap["quesclaim"]}"
            color = Color(0xFF8800)
            field {
                inline = true
                name = "**Name**"
                value = member?.nickname ?: user.username
            }
            field {
                inline = true
                name = "**Id**"
                value = "${user.id.value}"
            }
            field {
                name = "**Reason**"
                value = reason
            }
            if(member == null){
                field { name = "⚠️ Already Left The Server ⚠️" }
            }
            field { value = "-# You Have **30 Seconds** To Respond" }
            timestamp = Clock.System.now()
            footer{
                icon = interaction.user.avatar?.cdnUrl?.toUrl()
                text = interaction.user.username
            }
        }
    }

    interaction.respondEphemeral {
        content = "Exiting User ${user.mention} Confirmation Required. Please React Appropriately To The Above Embed."
    }

    newMsg.addReaction(ReactionEmoji.Unicode("✅"))
    newMsg.addReaction(ReactionEmoji.Unicode("❌"))

    val job = CoroutineScope(Dispatchers.Default).launch {
        delay(30.seconds)
        if(JimbotStorage.trackedExitConfirmations.containsKey(newMsg.id)){
            JimbotStorage.trackedExitConfirmations.remove(newMsg.id)
            newMsg.deleteAllReactions()
            interaction.channel.createEmbed {
                title = "Timed Out"
                description = "Exit Confirmation Timed Out After 30s."
            }
        }
    }

    val dbUser = us.getUserById(user.id.value)!!

    val firstTag = dbUser.tags.firstOrNull() ?: run {
        interaction.channel.createEmbed {
            title = "No Tags Found"
            color = Color(0xFF3300)
            description = "User ${user.mention} Has No Tags Associated With Their Account."
        }
        return
    }

    JimbotStorage.trackedExitConfirmations[newMsg.id] = ExitConfirmation(
        user = user,
        member = member,
        dbUser = dbUser,
        player = clashApi.getPlayer(firstTag),
        authorizer = interaction.user.asMember(guildId),
        reason = reason,
        autoCancelJob = job
    )
}

suspend fun confirmExit(msg: Message, ec: ExitConfirmation){

    val procEmbed = msg.reply {
        embed {
            title = "${emojiMap["sloading"]} Processing Please Wait ..."
            color = Color(0xAAFF00)
        }
    }

    val serverLogService: ServerLogService by inject(ServerLogService::class.java)
    val oldName = ec.member?.nickname ?: ec.user.username

    ec.member?.let{ mem ->
        val roleIds = mem.roleIds.map { it.value }
        rolesList.forEach { ri ->
            if(ri.id in roleIds) mem.removeRole(Snowflake(ri.id))
        }

        mem.addRole(Snowflake(roleAliasMap["newLns"]!!.id))
        mem.addRole(Snowflake(roleAliasMap["reApp"]!!.id))
        mem.edit {
            nickname = "RE ~ ${nickname?.split("~")[1]?.trim() ?: mem.username}"
        }
    }

    val _ = serverLogService.logUserExit(
        userId = ec.user.id.value,
        authorizerId = ec.authorizer.id.value,
        reason = ec.reason,
    )

    msg.channel.createEmbed {
        title = "${emojiMap["greentick"]} **Player $oldName Exited Successfully** ${emojiMap["greentick"]}"
        color = Color(0x88FF00)
        description = "Player $oldName Has Been Exited From All Clans And All Roles Are Removed."
        field {
            name = "Re Apply"
            value = "The Player Has Been Given The Re Apply Role And Moved To <#${channelsList["reApp"]}>"
        }
        authorFooter(ec.authorizer)
    }

    val exitChannel = msg.getGuild().getChannelOf<TextChannel>(Snowflake(channelsList["exitLog"]!!))
    exitChannel.createEmbed {
        title = "$oldName Has Been Exited"
        color = getRandomColor()
        ec.user.avatar?.cdnUrl?.toUrl()?.let{
            thumbnail {
                url = it
            }
        }
        field {
            inline = true
            name = "__**Discord Name**__"
            value = ec.user.username
        }
        field {
            inline = true
            name = "__**Discord ID**__"
            value = "${ec.user.id.value}"
        }
        field {
            name = "Reason"
            value = ec.reason
        }
        field {
            name = "__**Player Tag(s)**__ ~ __**Chocolate Clash**__"
            value = ec.dbUser.tags.joinToString("\n"){
                "[${it}](${getCocPlayerLink(it)}) ~ ${getChocolateTagWithLink(it,"CC")}"
            }
        }
        field {
            name = "__**Join Date**__"
            value = ec.member?.joinedAt?.epochSeconds?.let{
                "<t:$it:f> • <t:$it:R>"
            } ?: "User Not In The Server"
        }
        timestamp = Clock.System.now()
        authorFooter(ec.authorizer)
    }

    procEmbed.delete()
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleChocolateCommand(){
    val clashApi: ClashAPI by inject(ClashAPI::class.java)

    val playerTag = interaction.command.strings[ArgumentType.PlayerTag.n]?.let { if (it.startsWith('#')) it else "#$it" } ?: return

    val player = clashApi.getPlayer(playerTag)

    val client = HttpClient(CIO)
    val response = client.get(getChocolateLink(playerTag)).bodyAsText()
    client.close()
    val ccr = parseChocolatePage(player.clan?.name,response)

    interaction.respondPublic {
        playerEmbeds(player,ccr)
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleApproveCommand(force: Boolean = false){
    val validChannel = interaction.channel.asChannelOfOrNull<TextChannelThread>()

    if(validChannel == null || validChannel.parentId.value != channelsList["entry"]) {
        interaction.respondPublic {
            embed {
                title = "Not Allowed"
                color = Color(0xFF3300)
                description = "`Approve` And `FApprove` Commands Can Only Be Used In Forum Posts Where The Entry Process Is Not Completed Yet."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
        return
    }  // Invalid Channel

    if(validChannel.appliedTags.contains(Snowflake(tagList["comp"]!!))){
        interaction.respondPublic {
            embed {
                title = "Already Completed"
                color = Color(0xFF3300)
                description =
                    "`Approve` And `FApprove` Commands Can Only Be Used In Forum Posts Where The Entry Process Is Not Completed Yet."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
        return
    } // Already Done

    if(!force && validChannel.appliedTags.contains(Snowflake(tagList["miss"]!!))){
        interaction.respondPublic {
            embed {
                title = "Missing Requirements"
                color = Color(0xFF3300)
                description = "The User Has Missing Requirements,\n" +
                        "* To Re Check The Requirements Run `;restart` Command In The Players Entry Post Thread\n" +
                        "* After Re Verification\n" +
                        "> * If The Player Has Passed The Check Run The `;approve` Command In The Same Thread\n" +
                        "> * If The Player Has Failed Give Them More Time And Re Check Later\n" +
                        "* To Force Approve Them Use `;fapprove` Command In The Same Thread"
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
        return
    } // Missing Reqs

    val playerTag = validChannel.name.split(" | ")[1].trim().let { if (it.startsWith('#')) it else "#$it" }
    val mem = validChannel.owner.asMember(validChannel.guildId)

    val clashApi: ClashAPI by inject(ClashAPI::class.java)

    val player = clashApi.getPlayer(playerTag)

    val newMsg = interaction.channel.createMessage {
        content = "Are You Sure You Want To ${if(force) "Force " else ""}Approve ${mem.mention} ?"
        embed {
            title = "${player.name} | $playerTag"
            description = "[Chocolate Clash ${emojiMap["magnifying"]}](${getChocolateLink(playerTag)})"
            color = Color(0x85FFC7)
            field {
                name = "Make Sure FWA Base Is Correct And Check CC Before You Confirm."
            }
            field { value = "-# You Have **30 Seconds** To Respond" }
        }
    }

    interaction.respondEphemeral {
        content = "Approving User ${mem.mention} Confirmation Required. Please React Appropriately To The Above Embed."
    }

    newMsg.addReaction(ReactionEmoji.Unicode("✅"))
    newMsg.addReaction(ReactionEmoji.Unicode("❌"))
    val job = CoroutineScope(Dispatchers.Default).launch {
        delay(30.seconds)
        if(JimbotStorage.trackedApproveConfirmations.containsKey(newMsg.id)){
            JimbotStorage.trackedApproveConfirmations.remove(newMsg.id)
            newMsg.deleteAllReactions()
            interaction.channel.createEmbed {
                title = "Timed Out"
                description = "Approve Confirmation Timed Out After 30s."
            }
        }
    }
    JimbotStorage.trackedApproveConfirmations[newMsg.id] = CheckPlayer(interaction.user, job, player, mem, validChannel)
}

suspend fun approveCommandConfirmed(msg: Message, checkPlayer: CheckPlayer){
    val us: UserService by inject(UserService::class.java)

    updateMemberRoleGroup(checkPlayer.targetMember, "app", "New", true)
    updateMemberRoleGroup(checkPlayer.targetMember, "th${checkPlayer.player.townHallLevel}", "TH")

    val _ = us.approveUser(checkPlayer.targetMember.id.value, checkPlayer.player.tag)

    msg.channel.asChannelOf<TextChannelThread>().edit {
        applyTag(Snowflake(tagList["comp"]!!))
    }

    msg.channel.createEmbed {
        title = "Approval Successful"
        color = Color(0x00FF88)
        description = "${emojiMap["greentick"]} Player (${checkPlayer.player.name} | ${checkPlayer.player.tag}) Approved And Linked To Discord Account ${checkPlayer.targetMember.mention}"
    }

    val appChannel = checkPlayer.authorizer.guild.getChannel(Snowflake(channelsList["approved"]!!)) as TextChannel
    val peak = JimbotStorage.spots.firstOrNull{ it.th == checkPlayer.player.townHallLevel }?.queue?.firstOrNull()
    val clan = JimbotStorage.clansList.firstNotNullOfOrNull { if(it.value.mainRole == peak?.value) it.value else null }

    appChannel.createMessage {
        content = "Welcome To The Community ${checkPlayer.targetMember.mention}"
        embed{
            color = Color(0x00FF88)
            title = "${emojiMap["confetti"]} Congratulations, You Are Now Part Of $SERVER_NAME_WITH_EMOJI Family ${emojiMap["confetti"]}"
            description = injectEmoji(APPROVED_MESSAGE)
            authorFooter(checkPlayer.authorizer)
        }
        clan?.let{
            embed {
                title = "Potential Recruit"
                color = Color(0x00FF88)
                description = "<@${clan.leader.id}> The Newly Approved Member ${checkPlayer.targetMember.mention} Matches The Town Hall You Were Looking For."
                field {
                    name = "Entry Info"
                    value = checkPlayer.entryPost.mention
                }
                timestamp = Clock.System.now()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleRestartCommand(){
    interaction.channel.asChannelOfOrNull<TextChannelThread>()?.let{
        it.parentId.value == channelsList["entry"] && it.appliedTags.contains(Snowflake(tagList["miss"]!!))
    }?.let{
        val channel = interaction.channel.asChannelOf<TextChannelThread>()
        val tag = channel.name.split("|")[1].trim()
        val clashApi: ClashAPI by inject(ClashAPI::class.java)

        val player = clashApi.getPlayer(tag)
        val (reqsMet,reqsEmbedDesc) = playerReqsCheck(player)

        if(reqsMet){
            channel.edit {
                appliedTags?.remove(Snowflake(tagList["miss"]!!))
            }
        }

        interaction.respondPublic {
            embed {
                title = "${emojiMap["modhex"]} **Requirements Check ${if(reqsMet) "Passed" else "Failed"}** ${emojiMap["modhex"]}"
                color = Color(0x9B7EDE)
                description = reqsEmbedDesc
                if(!reqsMet){
                    field {
                        inline = true
                        name = "__**Still Missing**__"
                        value = "Please Fulfil The requirements Before Re Starting The Process."
                    }
                }
                timestamp = Clock.System.now()
                authorFooter()
            } // Reqs Check
        }
    } ?: run{
        interaction.respondPublic {
            embed {
                title = "Not Allowed"
                color = getRandomColor()
                description = "Restart Command Can Only Be Used In Forum Posts Where The Entry Process Is Paused"
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleRepCommand(add: Boolean = true){
    val user = interaction.command.members[ArgumentType.User.n] ?: return

    if(add){
        val clanName = interaction.command.strings[ArgumentType.Clan.n] ?: return
        val clanInfo = JimbotStorage.clansList.firstNotNullOfOrNull { if(it.value.name == clanName) it else null } ?: return
        val repRole = roleAliasMap["${clanInfo.key}Rep"]
        user.addRole(Snowflake(roleAliasMap["repLns"]!!.id))
        user.addRole(Snowflake(repRole!!.id))

        interaction.respondPublic {
            embed {
                title = "${emojiMap["greentick"]} Representative Created"
                color = Color(0x7EFF61)
                description = "${user.mention} Is Now A Representative Of Clan <@&${clanInfo.value.mainRole}>"
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }else{
        updateMemberRoleGroup(user,null,"Rep",true)
        interaction.respondPublic {
            embed {
                title = "${emojiMap["redcross"]} Representative Removed"
                color = Color(0xFF6161)
                description = "${user.mention} Is No Longer A Representative Of Any Clan."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleStaffCommand(add: Boolean = true){
    val user = interaction.command.members[ArgumentType.User.n] ?: return

    if(add){
        val clanName = interaction.command.strings[ArgumentType.Clan.n] ?: return
        val clanInfo = JimbotStorage.clansList.firstNotNullOfOrNull { if(it.value.name == clanName) it else null } ?: return
        val repRole = roleAliasMap["${clanInfo.key}s"]
        user.addRole(Snowflake(roleAliasMap["stfLns"]!!.id))
        user.addRole(Snowflake(repRole!!.id))

        interaction.respondPublic {
            embed {
                title = "${emojiMap["greentick"]} Staff Created"
                color = Color(0x7EFF61)
                description = "${user.mention} Is Now A Staff Of Clan <@&${clanInfo.value.mainRole}>"
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }else{
        updateMemberRoleGroup(user,null,"Staff",true)
        interaction.respondPublic {
            embed {
                title = "${emojiMap["redcross"]} Staff Removed"
                color = Color(0xFF6161)
                description = "${user.mention} Is No Longer A Staff Of Any Clan."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleM1Command(){
    val user = interaction.command.members[ArgumentType.User.n] ?: run{
        interaction.respondEphemeral {
            content = "not in members"
        }
        return
    }
    val remove = interaction.command.booleans["remove"] == true

    if(!remove){
        user.addRole(Snowflake(roleAliasMap["cwlLns"]!!.id))
        user.addRole(Snowflake(roleAliasMap["m1"]!!.id))

        interaction.respondPublic {
            embed {
                title = "${emojiMap["greentick"]} Promoted To M1 CWL"
                color = Color(0x7EFF61)
                description = "${user.mention} Is Now An M1 Player And Will Participate In M1 CWL Clan."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }else{
        user.removeRole(Snowflake(roleAliasMap["cwlLns"]!!.id))
        user.removeRole(Snowflake(roleAliasMap["m1"]!!.id))

        interaction.respondPublic {
            embed {
                title = "${emojiMap["redcross"]} Demoted From M1 CWL"
                color = Color(0xFF6161)
                description = "${user.mention} Is No Longer An M1 Player And Will Not Participate In M1 CWL Clan."
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleNewClanCommand(){
    log.info("inside function")
    val clanService by inject<ClanService>(ClanService::class.java)
    val userService by inject<UserService>(UserService::class.java)

    val response = interaction.deferEphemeralResponse()
    log.info("deferred response")

    val leader = interaction.command.users["leader"] ?: return
    val leaderDTO = userService.getUserById(leader.id.value) ?: return

    val clanName = interaction.command.strings["clan_full_name"] ?: return
    val clanAbbr = clanName.split(" ").joinToString("") { it.first().lowercase() }

    val clanTag = interaction.command.strings["clan_tag"] ?: return
    val clanColor = (interaction.command.strings[ArgumentType.Color.n])?.let{ parseColor(it) } ?: return

    val guild = interaction.guild
    val creationReason = "Clan Creation Requested By ${interaction.user.mention}"
    log.info("going inside try block")

    try{
        log.info("Trying To Create Clan $clanName ($clanTag) With Leader ${leader.username} (${leader.id.value})")
        val mainRole = guild.createRole {
            reason = creationReason
            name = clanName
            color = clanColor
        }
        val staffRole = guild.createRole {
            reason = creationReason
            name = "${clanAbbr.uppercase()} Staff"
        }
        val repRole = guild.createRole {
            reason = creationReason
            name = "${clanAbbr.uppercase()} Rep"
        }

        val category = guild.createCategory("[\uD83D\uDEE1]~$clanName"){
            reason = creationReason
        }

        val announcementChannel = guild.createTextChannel("\uD83D\uDCE2-$clanAbbr-announcements"){
            basicSetup(creationReason,category.id,clanName,"Announcements For",guild.id)
            viewOnly(mainRole.id)
            viewOnly(roleAliasMap["co"]!!.sf)
        }

        val staffChannel = guild.createTextChannel("\uD83D\uDD74-$clanAbbr-staff"){
            basicSetup(creationReason,category.id,clanName,"Staff Channel For",guild.id)
            fullAccess(staffRole.id)
        }

        val chatChannel = guild.createTextChannel("\uD83D\uDCAC-$clanAbbr-chat"){
            basicSetup(creationReason,category.id,clanName,"Chat Channel For",guild.id)
            fullAccess(mainRole.id)
        }

        val clanCapitalChatChannel = guild.createTextChannel("⛰-$clanAbbr-clan-capital-chat"){
        basicSetup(creationReason,category.id,clanName,"Capital Chat Channel For",guild.id)
            fullAccess(mainRole.id)
            fullAccess(roleAliasMap["carl"]!!.sf)
        }

        val botSpamChannel = guild.createTextChannel("\uD83E\uDD16-$clanAbbr-bot-spam"){
            basicSetup(creationReason,category.id,clanName,"Bot Spam Channel For",guild.id)
            fullAccess(mainRole.id)
        }

        val donationsLogChannel = guild.createTextChannel("\uD83D\uDDF3-$clanAbbr-donation-log"){
            basicSetup(creationReason,category.id,clanName,"Donation Logs Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val donationSummaryChannel = guild.createTextChannel("\uD83D\uDCCA-$clanAbbr-donation-summary"){
            basicSetup(creationReason,category.id,clanName,"Donation Summary Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val warLogChannel = guild.createTextChannel("\uD83E\uDE96-$clanAbbr-war-log"){
            basicSetup(creationReason,category.id,clanName,"War Logs Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val clanLogChannel = guild.createTextChannel("\uD83D\uDCDD-$clanAbbr-clan-log"){
            basicSetup(creationReason,category.id,clanName,"Clan Logs Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val feedChannel = guild.createTextChannel("\uD83D\uDCDC-$clanAbbr-feed"){
            basicSetup(creationReason,category.id,clanName,"Clan Feed Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val capitalGoldTrackerChannel = guild.createTextChannel("\uD83E\uDE99-$clanAbbr-capital-gold-tracker"){
            basicSetup(creationReason,category.id,clanName,"Capital Gold Tracker Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val clanGamesChannel = guild.createTextChannel("\uD83C\uDFB2-$clanAbbr-clan-games"){
            basicSetup(creationReason,category.id,clanName,"Clan Games Channel For",guild.id)
            viewOnly(mainRole.id)
        }

        val voiceChannel = guild.createVoiceChannel("\uD83C\uDFA4-$clanAbbr-voice"){
            reason = creationReason
            parentId = category.id
            addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,guild.id).apply {
                denied += Permission.ViewChannel + Permission.Connect
            }.toOverwrite())
            addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,roleAliasMap["lead"]!!.sf).apply {
                allowed += Permission.ViewChannel +
                        Permission.Connect +
                        Permission.Speak +
                        Permission.PrioritySpeaker +
                        Permission.MuteMembers +
                        Permission.DeafenMembers +
                        Permission.MoveMembers +
                        Permission.SendMessages
            }.toOverwrite())
            addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,mainRole.id).apply {
                allowed += Permission.ViewChannel +
                        Permission.Connect +
                        Permission.Speak +
                        Permission.SendMessages
            }.toOverwrite())
        }

        log.info("Clan $clanName ($clanTag) Created Successfully.")

        val clanDTO = ClanDTO(
            name = clanName,
            abbreviation = clanAbbr,
            tag = clanTag,
            leader = leaderDTO,
            mainRole = mainRole.id.value,
            staffRole = staffRole.id.value,
            repRole = repRole.id.value,
            category = category.id.value,
            announcementChannel = announcementChannel.id.value,
            staffChannel = staffChannel.id.value,
            chatChannel = chatChannel.id.value,
            clanCapitalChatChannel = clanCapitalChatChannel.id.value,
            botSpamChannel = botSpamChannel.id.value,
            donationsLogChannel = donationsLogChannel.id.value,
            donationSummaryChannel = donationSummaryChannel.id.value,
            warLogChannel = warLogChannel.id.value,
            clanLogChannel = clanLogChannel.id.value,
            feedChannel = feedChannel.id.value,
            capitalGoldTrackerChannel = capitalGoldTrackerChannel.id.value,
            clanGamesChannel = clanGamesChannel.id.value,
            voiceChannel = voiceChannel.id.value,
        )

        val _ = clanService.addNewClan(clanDTO)
        JimbotStorage.refreshClansList()

        response.respond {
            content = "Clan Created Successfully"
        }
    }catch (e: Exception){
        response.respond {
            content = "Error Creating Clan"
        }
        log.error(e.stackTraceToString())
        return
    }
}

fun TextChannelCreateBuilder.basicSetup(creationReason: String,categoryId: Snowflake,clanName: String,message: String,id: Snowflake){
    reason = creationReason
    parentId = categoryId
    topic = "$message $clanName"
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,id).apply {
        denied += Permission.ViewChannel
    }.toOverwrite())
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,roleAliasMap["lead"]!!.sf).apply {
        allowed += Permission.ViewChannel
    }.toOverwrite())
}

fun TextChannelCreateBuilder.viewOnly(id: Snowflake){
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,id).apply {
        allowed += Permission.ViewChannel
        denied += Permission.SendMessages + Permission.SendMessagesInThreads + Permission.CreatePublicThreads + Permission.CreatePrivateThreads
    }.toOverwrite())
}

fun TextChannelCreateBuilder.fullAccess(id: Snowflake){
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role,id).apply {
        allowed += Permission.ViewChannel
    }.toOverwrite())
}


suspend fun GuildChatInputCommandInteractionCreateEvent.sendError(desc: String){
    interaction.respondEphemeral {
        embed{
            title = "${emojiMap["redcross"]} Failed ${emojiMap["redcross"]}"
            color = Color(0x850322)
            description = desc
            timestamp = Clock.System.now()
        }
    }
}