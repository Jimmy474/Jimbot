package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.*
import com.jimmy.classes.ArgumentType.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanDTO
import com.jimmy.database.ClanService
import com.jimmy.database.UserService
import com.jimmy.getRandomColor
import com.jimmy.klash.api.KlashAPI
import com.jimmy.parseColor
import com.jimmy.withPrefix
import dev.kord.common.entity.OverwriteType
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.*
import dev.kord.core.behavior.channel.asChannelOf
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.Category
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.channel.VoiceChannel
import dev.kord.rest.builder.channel.PermissionOverwriteBuilder
import dev.kord.rest.builder.channel.TextChannelCreateBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.toList
import org.koin.java.KoinJavaComponent.inject
import java.time.OffsetDateTime

@SlashCommand
@AutoDefer(true)
class NewClan : BaseManagementCommand() {
    override val description: String = "Creates A New Clan And Associated Channels With The Given Name."
    override val arguments: List<Argument> = listOf(
        Argument(User, false, "leader"),
        Argument(ClanTag, false, "clan_tag"),
        Argument(Category, name = "category"),
        Argument(Role, name = "clan_main_role"),
        Argument(Role, name = "clan_staff_role"),
        Argument(Role, name = "clan_rep_role"),
        Argument(ArgumentType.String, name = "clan_abbreviation"),
        Argument(Color, name = "clan_color"),
    )

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredEphemeral ?: return
        with(context.event) {
            val clanService by inject<ClanService>(ClanService::class.java)
            val userService by inject<UserService>(UserService::class.java)
            val cs by inject<KlashAPI>(KlashAPI::class.java)

            val guild = interaction.guild

            val leader = interaction.command.users["leader"] ?: run {
                response.respond { content = "Leader is required." }
                return
            }
            val leaderDTO = userService.getUserById(leader.id.value) ?: run {
                response.respond { content = "Leader not found." }
                return
            }

            val clanTag = interaction.command.strings["clan_tag"]?.withPrefix("#") ?: run {
                response.respond { content = "Clan tag is required." }
                return
            }

            try {
                val clan = cs.getClan(clanTag)
                val clanAbbr = interaction.command.strings["clan_abbreviation"]?.lowercase() ?: clan.name.split(" ")
                    .joinToString("") { it.first().lowercase() }
                val creationReason = "Clan Creation Requested By ${interaction.user.mention}"
                val category = interaction.command.channels["category"]?.asChannelOfOrNull<Category>()
                    ?: guild.createCategory("[\uD83D\uDEE1]~${clan.name}") {
                        reason = creationReason
                    }
                val channels = category.channels.toList()

                val syncCat = guild.getChannelOfOrNull<Category>(SyncHelper.category) ?: return
                val syncChannels = syncCat.channels.toList()

                val mainRole = interaction.command.roles["clan_main_role"] ?: guild.createRole {
                    reason = creationReason
                    name = clan.name
                    color =
                        interaction.command.strings["clan_color"]?.let { parseColor(it) } ?: getRandomColor()
                }
                val staffRole = interaction.command.roles["clan_staff_role"] ?: guild.createRole {
                    reason = creationReason
                    name = "${clanAbbr.uppercase()} Staff"
                }
                val repRole = interaction.command.roles["clan_rep_role"] ?: guild.createRole {
                    reason = creationReason
                    name = "${clanAbbr.uppercase()} Rep"
                }

                val announcementChannel = channels.firstOrNull { it.name == "\uD83D\uDCE2-$clanAbbr-announcements" }
                    ?.asChannelOf<TextChannel>() ?: guild.createTextChannel("\uD83D\uDCE2-$clanAbbr-announcements") {
                    basicSetup(creationReason, category.id, clan.name, "Announcements For", guild.id)
                    viewOnly(mainRole.id)
                    viewOnly(roleAliasMap["co"]!!.sf)
                }
                val staffChannel =
                    channels.firstOrNull { it.name == "\uD83D\uDD74-$clanAbbr-staff" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83D\uDD74-$clanAbbr-staff") {
                            basicSetup(creationReason, category.id, clan.name, "Staff Channel For", guild.id)
                            fullAccess(staffRole.id)
                        }
                val chatChannel =
                    channels.firstOrNull { it.name == "\uD83D\uDCAC-$clanAbbr-chat" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83D\uDCAC-$clanAbbr-chat") {
                            basicSetup(creationReason, category.id, clan.name, "Chat Channel For", guild.id)
                            fullAccess(mainRole.id)
                        }
                val leaderboardChannel =
                    channels.firstOrNull { it.name == "🗿-$clanAbbr-leaderboard" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("🗿-$clanAbbr-leaderboard") {
                            basicSetup(creationReason, category.id, clan.name, "Leaderboard Channel For", guild.id)
                            fullAccess(roleAliasMap["co"]!!.sf)
                            fullAccess(staffRole.id)
                            viewOnly(mainRole.id)
                        }
                val clanCapitalChatChannel =
                    channels.firstOrNull { it.name == "⛰-$clanAbbr-clan-capital-chat" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("⛰-$clanAbbr-clan-capital-chat") {
                            basicSetup(creationReason, category.id, clan.name, "Capital Chat Channel For", guild.id)
                            fullAccess(mainRole.id)
                        }
                val botSpamChannel =
                    channels.firstOrNull { it.name == "\uD83E\uDD16-$clanAbbr-bot-spam" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83E\uDD16-$clanAbbr-bot-spam") {
                            basicSetup(creationReason, category.id, clan.name, "Bot Spam Channel For", guild.id)
                            fullAccess(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val donationsLogChannel = channels.firstOrNull { it.name == "\uD83D\uDDF3-$clanAbbr-donation-log" }
                    ?.asChannelOf<TextChannel>() ?: guild.createTextChannel("\uD83D\uDDF3-$clanAbbr-donation-log") {
                    basicSetup(creationReason, category.id, clan.name, "Donation Logs Channel For", guild.id)
                    viewOnly(mainRole.id)
                    fullAccess(roleAliasMap["lead"]!!.sf)
                }
                val donationSummaryChannel =
                    channels.firstOrNull { it.name == "\uD83D\uDCCA-$clanAbbr-donation-summary" }
                        ?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83D\uDCCA-$clanAbbr-donation-summary") {
                            basicSetup(creationReason, category.id, clan.name, "Donation Summary Channel For", guild.id)
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val warLogChannel =
                    channels.firstOrNull { it.name == "\uD83E\uDE96-$clanAbbr-war-log" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83E\uDE96-$clanAbbr-war-log") {
                            basicSetup(creationReason, category.id, clan.name, "War Logs Channel For", guild.id)
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val clanLogChannel =
                    channels.firstOrNull { it.name == "\uD83D\uDCDD-$clanAbbr-clan-log" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83D\uDCDD-$clanAbbr-clan-log") {
                            basicSetup(creationReason, category.id, clan.name, "Clan Logs Channel For", guild.id)
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val feedChannel =
                    channels.firstOrNull { it.name == "\uD83D\uDCDC-$clanAbbr-feed" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83D\uDCDC-$clanAbbr-feed") {
                            basicSetup(creationReason, category.id, clan.name, "Clan Feed Channel For", guild.id)
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val capitalGoldTrackerChannel =
                    channels.firstOrNull { it.name == "\uD83E\uDE99-$clanAbbr-capital-gold-tracker" }
                        ?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83E\uDE99-$clanAbbr-capital-gold-tracker") {
                            basicSetup(
                                creationReason,
                                category.id,
                                clan.name,
                                "Capital Gold Tracker Channel For",
                                guild.id
                            )
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val clanGamesChannel =
                    channels.firstOrNull { it.name == "\uD83C\uDFB2-$clanAbbr-clan-games" }?.asChannelOf<TextChannel>()
                        ?: guild.createTextChannel("\uD83C\uDFB2-$clanAbbr-clan-games") {
                            basicSetup(creationReason, category.id, clan.name, "Clan Games Channel For", guild.id)
                            viewOnly(mainRole.id)
                            fullAccess(roleAliasMap["lead"]!!.sf)
                        }
                val repTalkChannel = syncChannels.firstOrNull { it.name == "\uD83D\uDDE3\uFE0F-$clanAbbr-reps-talk" }
                    ?.asChannelOf<TextChannel>() ?: guild.createTextChannel("\uD83D\uDDE3\uFE0F-$clanAbbr-reps-talk") {
                    basicSetup(
                        creationReason,
                        SyncHelper.category,
                        clan.name,
                        "Representative Talk Channel For",
                        guild.id
                    )
                    fullAccess(repRole.id)
                    fullAccess(roleAliasMap["lead"]!!.sf)
                }
                val voiceChannel =
                    channels.firstOrNull { it.name == "\uD83C\uDFA4-$clanAbbr-voice" }?.asChannelOf<VoiceChannel>()
                        ?: guild.createVoiceChannel("\uD83C\uDFA4-$clanAbbr-voice") {
                            reason = creationReason
                            parentId = category.id
                            addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, guild.id).apply {
                                denied += Permission.ViewChannel + Permission.Connect + Permission.Speak + Permission.PrioritySpeaker + Permission.MuteMembers + Permission.DeafenMembers + Permission.MoveMembers + Permission.SendMessages
                            }.toOverwrite())
                            addOverwrite(
                                PermissionOverwriteBuilder(
                                    OverwriteType.Role,
                                    roleAliasMap["lead"]!!.sf
                                ).apply {
                                    allowed += Permission.ViewChannel + Permission.Connect + Permission.Speak + Permission.PrioritySpeaker + Permission.MuteMembers + Permission.DeafenMembers + Permission.MoveMembers + Permission.SendMessages
                                }.toOverwrite()
                            )
                            addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, mainRole.id).apply {
                                allowed += Permission.ViewChannel + Permission.Connect + Permission.Speak + Permission.SendMessages
                            }.toOverwrite())
                        }

                log.info("Clan ${clan.name} ($clanTag) Created Successfully.")

                val clanDTO = ClanDTO(
                    id = 0UL,
                    name = clan.name,
                    abbreviation = clanAbbr,
                    tag = clanTag,
                    isFWA = false,
                    thMin = JimbotStorage.thRange.first,
                    thMax = JimbotStorage.thRange.last,
                    leader = leaderDTO,
                    trackedIds = ClanTrackedIds(
                        mainRole = mainRole.id.value,
                        staffRole = staffRole.id.value,
                        repRole = repRole.id.value,
                        category = category.id.value,
                        announcementChannel = announcementChannel.id.value,
                        staffChannel = staffChannel.id.value,
                        chatChannel = chatChannel.id.value,
                        leaderboardChannel = leaderboardChannel.id.value,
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
                        repTalkChannel = repTalkChannel.id.value
                    ),
                    lastWarLogUpdate = OffsetDateTime.now().minusDays(1),
                    lastRaidSeasonUpdate = OffsetDateTime.now().minusDays(1),
                )

                val _ = clanService.addNewClan(clanDTO)
                JimbotStorage.refreshClansList()

                response.respond {
                    content = "Clan Created Successfully"
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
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
        denied += Permission.ViewChannel + Permission.SendMessages + Permission.SendMessagesInThreads + Permission.CreatePublicThreads + Permission.CreatePrivateThreads
    }.toOverwrite())
    fullAccess(roleAliasMap["lead"]!!.sf)
}

fun TextChannelCreateBuilder.viewOnly(id: Snowflake) {
    addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, id).apply {
        allowed += Permission.ViewChannel
    }.toOverwrite())
}

fun TextChannelCreateBuilder.fullAccess(id: Snowflake, type: OverwriteType = OverwriteType.Role) {
    addOverwrite(PermissionOverwriteBuilder(type, id).apply {
        allowed += Permission.ViewChannel + Permission.SendMessages + Permission.SendMessagesInThreads + Permission.CreatePublicThreads + Permission.CreatePrivateThreads
    }.toOverwrite())
}

