package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.channelsList
import com.jimmy.classes.tagList
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanDTO
import com.jimmy.database.PlayerService
import com.jimmy.database.ServerLogService
import com.jimmy.database.UserService
import com.jimmy.klash.api.KlashAPI
import com.jimmy.klash.model.Player
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Member
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.message.EmbedBuilder
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
@AutoDefer
class Enter : BaseClanCommand() {
    override val description: String = "Assigns Appropriate Clan Roles To A User Based On All Linked Accounts."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = context.deferredPublic ?: return
            val validChannel = interaction.channel.asChannelOfOrNull<TextChannelThread>()
            when {
                (validChannel == null || validChannel.parentId.value != channelsList["entry"]) -> "Not Allowed"
                (validChannel.appliedTags.contains(Snowflake(tagList["comp"]!!))) -> "Already Completed"
                else -> null
            }?.let {
                response.sendError("`Enter` Command Can Only Be Used In Forum Posts Where The Entry Process Is Not Completed Yet.")
                return
            }

            val us by inject<UserService>(UserService::class.java)
            val sls by inject<ServerLogService>(ServerLogService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)

            val member = interaction.command.members[ArgumentType.User.n] ?: run {
                response.sendError("User not found in this server.")
                return
            }
            val [id, players] = us.getUserById(member.id.value) ?: run {
                response.sendError("User is not linked in the database.")
                return
            }

            if (players.isEmpty()) {
                response.sendError("${JimbotStorage.emojiMap["bullet"]} Member Has No Linked Accounts.\n${JimbotStorage.emojiMap["bullet"]} Approve Member First To Link An Account.")
                return
            }

            val p2c = getPlayerToClanList(member.id.value, false)

            if (p2c.isEmpty()) {
                response.sendError("${JimbotStorage.emojiMap["bullet"]} No Linked Account Of Player Is In Any Family Clan.")
                return
            }

            val belowClanRange = p2c.firstOrNull { [player, clan] -> player.townHallLevel < clan.thMin }
            if (belowClanRange != null) {
                val [player, clan] = belowClanRange
                response.sendError(
                    "${JimbotStorage.emojiMap["redcross"]} ${player.name} is below ${clan.name}'s Town Hall range " +
                            "(TH${clan.thMin}-TH${clan.thMax}); TH${player.townHallLevel} is not eligible for this clan."
                )
                return
            }

            updateMemberRoleGroup(member, null, "New", true)
            manageClanRoles(member, p2c.map { it.second.abbreviation })
            val _ = us.joinClanUser(id)
            p2c.forEach { [p, c] ->
                val _ = ps.joinClan(p.tag, c.id)
                val _ = sls.logUserJoin(id, c.name, interaction.user.id.value)
            }

            manageClanNicknames(member, p2c)
            validChannel?.edit { applyTag(Snowflake(tagList["comp"]!!)) }

            val p2cString = p2c.joinToString("\n") { [p, c] ->
                "[${p.name} ~ ${p.tag}](${getCocPlayerLink(p.tag)}) In [${c.name} ~ ${c.tag}](${getCocClanLink(c.tag)})"
            }

            p2c.mapNotNull { interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(it.second.trackedIds.chatChannel)) }.forEach {
                it.createEmbed {
                    clanJoinedEmbed(member, p2cString)
                }
            }

            val memLog = interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(channelsList["memLog"]!!))
            memLog?.createEmbed { clanJoinedEmbed(member, p2cString) }

            response.respond { content = "Player Linked With Clan Successfully" }
        }
    }

    private fun EmbedBuilder.clanJoinedEmbed(member: Member, p2cString: String) {
        title = "${JimbotStorage.emojiMap["confetti"]} ${member.nickname} Joined Family Clan ${JimbotStorage.emojiMap["confetti"]}"
        color = Color(0x478500)
        field {
            name = "Accounts In Clans"
            value = p2cString
        }
        timestamp = Clock.System.now()
        authorFooter(member)
    }

    suspend fun DeferredPublicMessageInteractionResponseBehavior.sendError(desc: String) {
        respond {
            embed {
                title = "${JimbotStorage.emojiMap["redcross"]} Failed ${JimbotStorage.emojiMap["redcross"]}"
                color = Color(0x850322)
                description = desc
                timestamp = Clock.System.now()
            }
        }
    }
}

suspend fun getPlayerToClanList(userId: ULong, activeOnly: Boolean): List<Pair<Player, ClanDTO>> {
    val us by inject<UserService>(UserService::class.java)
    val cApi by inject<KlashAPI>(KlashAPI::class.java)

    val dbUser = us.getUserById(userId) ?: return emptyList()
    val activePlayers = if (activeOnly) dbUser.players.filter { it.clanId != null } else dbUser.players
    val players = activePlayers.map { cApi.getPlayer(it.id) }
    return players.mapNotNull { p ->
        JimbotStorage.clansList.firstOrNull { it.tag.equals(p.clan?.tag, ignoreCase = true) }?.let { p to it }
    }
}
