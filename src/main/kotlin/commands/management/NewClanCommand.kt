package com.jimmy.commands.management

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanDTO
import com.jimmy.database.ClanService
import com.jimmy.database.UserService
import dev.kord.common.entity.OverwriteType
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.createCategory
import dev.kord.core.behavior.createRole
import dev.kord.core.behavior.createTextChannel
import dev.kord.core.behavior.createVoiceChannel
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.channel.PermissionOverwriteBuilder
import dev.kord.rest.builder.channel.TextChannelCreateBuilder
import org.koin.java.KoinJavaComponent.inject

class NewClanCommand : BaseManagementCommand() {
    override val sub: SubCommandType = NewClan
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.String, false, "clan_full_name"),
        Argument(ArgumentType.ClanTag, false, "clan_tag"),
        Argument(ArgumentType.User, false, "leader"),
        Argument(ArgumentType.Color, false)
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanService by inject<ClanService>(ClanService::class.java)
            val userService by inject<UserService>(UserService::class.java)

            val response = interaction.deferEphemeralResponse()

            val leader = interaction.command.users["leader"] ?: return
            val leaderDTO = userService.getUserById(leader.id.value) ?: return

            val clanName = interaction.command.strings["clan_full_name"] ?: return
            val clanAbbr = clanName.split(" ").joinToString("") { it.first().lowercase() }

            val clanTag = interaction.command.strings["clan_tag"] ?: return
            val clanColor = (interaction.command.strings[ArgumentType.Color.n])?.let { parseColor(it) } ?: return

            val guild = interaction.guild
            val creationReason = "Clan Creation Requested By ${interaction.user.mention}"

            try {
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

                val category = guild.createCategory("[\uD83D\uDEE1]~$clanName") {
                    reason = creationReason
                }

                val announcementChannel = guild.createTextChannel("\uD83D\uDCE2-$clanAbbr-announcements") {
                    basicSetup(creationReason, category.id, clanName, "Announcements For", guild.id)
                    viewOnly(mainRole.id)
                    viewOnly(roleAliasMap["co"]!!.sf)
                }

                val staffChannel = guild.createTextChannel("\uD83D\uDD74-$clanAbbr-staff") {
                    basicSetup(creationReason, category.id, clanName, "Staff Channel For", guild.id)
                    fullAccess(staffRole.id)
                }

                val chatChannel = guild.createTextChannel("\uD83D\uDCAC-$clanAbbr-chat") {
                    basicSetup(creationReason, category.id, clanName, "Chat Channel For", guild.id)
                    fullAccess(mainRole.id)
                }

                val clanCapitalChatChannel = guild.createTextChannel("⛰-$clanAbbr-clan-capital-chat") {
                    basicSetup(creationReason, category.id, clanName, "Capital Chat Channel For", guild.id)
                    fullAccess(mainRole.id)
                    fullAccess(roleAliasMap["carl"]!!.sf)
                }

                val botSpamChannel = guild.createTextChannel("\uD83E\uDD16-$clanAbbr-bot-spam") {
                    basicSetup(creationReason, category.id, clanName, "Bot Spam Channel For", guild.id)
                    fullAccess(mainRole.id)
                }

                val donationsLogChannel = guild.createTextChannel("\uD83D\uDDF3-$clanAbbr-donation-log") {
                    basicSetup(creationReason, category.id, clanName, "Donation Logs Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val donationSummaryChannel = guild.createTextChannel("\uD83D\uDCCA-$clanAbbr-donation-summary") {
                    basicSetup(creationReason, category.id, clanName, "Donation Summary Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val warLogChannel = guild.createTextChannel("\uD83E\uDE96-$clanAbbr-war-log") {
                    basicSetup(creationReason, category.id, clanName, "War Logs Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val clanLogChannel = guild.createTextChannel("\uD83D\uDCDD-$clanAbbr-clan-log") {
                    basicSetup(creationReason, category.id, clanName, "Clan Logs Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val feedChannel = guild.createTextChannel("\uD83D\uDCDC-$clanAbbr-feed") {
                    basicSetup(creationReason, category.id, clanName, "Clan Feed Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val capitalGoldTrackerChannel = guild.createTextChannel("\uD83E\uDE99-$clanAbbr-capital-gold-tracker") {
                    basicSetup(creationReason, category.id, clanName, "Capital Gold Tracker Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val clanGamesChannel = guild.createTextChannel("\uD83C\uDFB2-$clanAbbr-clan-games") {
                    basicSetup(creationReason, category.id, clanName, "Clan Games Channel For", guild.id)
                    viewOnly(mainRole.id)
                }

                val repTalkChannel = guild.createTextChannel("\uD83D\uDDE3\uFE0F-$clanAbbr-reps-talk") {
                    basicSetup(
                        creationReason,
                        SyncHelper.category,
                        clanName,
                        "Representative Talk Channel For",
                        guild.id
                    )
                    fullAccess(repRole.id)
                }

                val voiceChannel = guild.createVoiceChannel("\uD83C\uDFA4-$clanAbbr-voice") {
                    reason = creationReason
                    parentId = category.id
                    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, guild.id).apply {
                        denied += Permission.ViewChannel + Permission.Connect
                    }.toOverwrite())
                    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, roleAliasMap["lead"]!!.sf).apply {
                        allowed += Permission.ViewChannel +
                                Permission.Connect +
                                Permission.Speak +
                                Permission.PrioritySpeaker +
                                Permission.MuteMembers +
                                Permission.DeafenMembers +
                                Permission.MoveMembers +
                                Permission.SendMessages
                    }.toOverwrite())
                    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, mainRole.id).apply {
                        allowed += Permission.ViewChannel +
                                Permission.Connect +
                                Permission.Speak +
                                Permission.SendMessages
                    }.toOverwrite())
                }

                log.info("Clan $clanName ($clanTag) Created Successfully.")

                val clanDTO = ClanDTO(
                    id = 0UL,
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
                    repTalkChannel = repTalkChannel.id.value,
                )

                val _ = clanService.addNewClan(clanDTO)
                JimbotStorage.refreshClansList()

                response.respond {
                    content = "Clan Created Successfully"
                }
            } catch (e: Exception) {
                response.respond {
                    content = "Error Creating Clan"
                }
                log.error(e.stackTraceToString())
                return
            }
        }
    }
}

fun TextChannelCreateBuilder.basicSetup(
    creationReason: String,
    categoryId: Snowflake,
    clanName: String,
    message: String,
    id: Snowflake
) {
    reason = creationReason
    parentId = categoryId
    topic = "$message $clanName"
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, id).apply {
        denied += Permission.ViewChannel
    }.toOverwrite())
    fullAccess(roleAliasMap["lead"]!!.sf)
}

fun TextChannelCreateBuilder.viewOnly(id: Snowflake) {
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, id).apply {
        allowed += Permission.ViewChannel
        denied += Permission.SendMessages + Permission.SendMessagesInThreads + Permission.CreatePublicThreads + Permission.CreatePrivateThreads
    }.toOverwrite())
}

fun TextChannelCreateBuilder.fullAccess(id: Snowflake) {
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, id).apply {
        allowed += Permission.ViewChannel
    }.toOverwrite())
}