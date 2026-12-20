package com.jimmy.commands.clan

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import com.jimmy.database.UserService
import com.jimmy.klash.api.KlashAPI
import com.jimmy.thLinkEmbed
import com.jimmy.updateMemberRoleGroup
import dev.kord.core.behavior.GuildBehavior
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Member
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
@AutoDefer
class RefreshTHRoles : BaseClanCommand() {
    override val description: String = "Refreshes Town Hall roles for clan members."
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.User),
        Argument(ArgumentType.Clan),
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.members[ArgumentType.User.n]
            val clanTag = interaction.command.strings[ArgumentType.Clan.n]
            val response = context.deferredPublic ?: return

            if (user != null && clanTag != null) {
                response.respond { content = "Only one of user or clan may be specified." }
                return
            }

            val updated = when {
                user != null -> refreshMembers(listOf(user))

                clanTag != null -> {
                    val clan = JimbotStorage.clansMap[clanTag]
                    if (clan == null) {
                        response.respond { content = "Clan not found." }
                        return
                    }
                    refreshClan(clan.id, interaction.guild)
                }

                else -> JimbotStorage.clansList.sumOf { refreshClan(it.id, interaction.guild) }
            }
            response.respond { content = "Town Hall roles refreshed. $updated member(s) had their role changed." }
        }
    }

    private suspend fun refreshClan(clanId: ULong, guild: GuildBehavior): Int {
        val playerService by inject<PlayerService>(PlayerService::class.java)
        val clashApi by inject<KlashAPI>(KlashAPI::class.java)
        val players = playerService.getPlayersByClanId(clanId,1,100)
        val members = players.groupBy { it.userId }.mapNotNull { [userId, userPlayers] ->
            val player = userPlayers.map { it to clashApi.getPlayer(it.id) }
                .maxByOrNull { it.second.townHallLevel } ?: return@mapNotNull null
            TownHallMember(guild.getMember(dev.kord.common.entity.Snowflake(userId)), player.second.townHallLevel)
        }
        return refreshMembersByPlayers(members)
    }

    private suspend fun refreshMembers(members: List<Member>): Int {
        val clashApi by inject<KlashAPI>(KlashAPI::class.java)
        val userService by inject<UserService>(UserService::class.java)
        val townHallMembers = members.mapNotNull { member ->
            val user = userService.getUserById(member.id.value) ?: return@mapNotNull null
            val player = user.players.map { it to clashApi.getPlayer(it.id) }
                .maxByOrNull { it.second.townHallLevel } ?: return@mapNotNull null
            TownHallMember(member, player.second.townHallLevel)
        }
        return refreshMembersByPlayers(townHallMembers)
    }

    private suspend fun refreshMembersByPlayers(players: List<TownHallMember>): Int {
        val thRoles = JimbotStorage.roleGroupMap["TH"]?.roles ?: return 0
        var updated = 0
        players.forEach { (member, townHall) ->
            if (townHall !in JimbotStorage.thRange) return@forEach
            val expected = thRoles.firstOrNull { role -> role.aliases.contains("th$townHall") } ?: return@forEach
            val current = thRoles.firstOrNull { role -> role.sf in member.roleIds }
            if (current?.id == expected.id) return@forEach

            updateMemberRoleGroup(member, "th$townHall", "TH")
            member.getDmChannel().createMessage {
                content = "Congratulations on reaching Town Hall $townHall, Your Town Hall role has been updated to TH$townHall."

                thLinkEmbed(townHall.toLong())
            }
            updated++
        }
        return updated
    }
}

private data class TownHallMember(val member: Member, val townHall: Int)
