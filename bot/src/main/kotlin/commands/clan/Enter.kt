package com.jimmy.commands.clan

import com.jimmy.*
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
import com.lycoon.clashapi.core.ClashAPI
import com.lycoon.clashapi.models.player.Player
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.asChannelOfOrNull
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.channel.thread.TextChannelThread
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.channel.thread.applyTag
import dev.kord.rest.builder.message.embed
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class Enter : BaseClanCommand() {
    override val description: String = "Assigns Appropriate Clan Roles To A User Based On All Linked Accounts."
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val validChannel = interaction.channel.asChannelOfOrNull<TextChannelThread>()
            when {
                (validChannel == null || validChannel.parentId.value != channelsList["entry"]) -> "Not Allowed"
                (validChannel.appliedTags.contains(Snowflake(tagList["comp"]!!))) -> "Already Completed"
                else -> null
            }?.let {
                interaction.respondPublic {
                    embed {
                        title = it
                        color = Color(0xFF3300)
                        description =
                            "`Enter` Command Can Only Be Used In Forum Posts Where The Entry Process Is Not Completed Yet."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                return
            }

            val us by inject<UserService>(UserService::class.java)
            val sls by inject<ServerLogService>(ServerLogService::class.java)
            val ps by inject<PlayerService>(PlayerService::class.java)

            val member = interaction.command.members[ArgumentType.User.n] ?: return
            val dbUser = us.getUserById(member.id.value) ?: return

            if (dbUser.players.isEmpty()) {
                sendError("${JimbotStorage.emojiMap["bullet"]} Member Has No Linked Accounts.\n${JimbotStorage.emojiMap["bullet"]} Approve Member First To Link An Account.")
                return
            }

            val p2c = getPlayerToClanList(member.id.value)

            if (p2c.isEmpty()) {
                sendError("${JimbotStorage.emojiMap["bullet"]} No Linked Account Of Player Is In Any Family Clan.")
                return
            }

            updateMemberRoleGroup(member, null, "New", true)
            manageClanRoles(member, p2c.map { it.second.abbreviation })
            val _ = us.joinClanUser(dbUser.id)
            p2c.forEach { (p, c) ->
                val _ = ps.joinClan(p.tag, c.id)
                val _ = sls.logUserJoin(dbUser.id, c.name, interaction.user.id.value)
            }

            manageClanNicknames(member, p2c)

            val p2cString = p2c.joinToString("\n") { (p, c) ->
                "[${p.name} ~ ${p.tag}](${getCocPlayerLink(p.tag)}) In [${c.name} ~ ${c.tag}](${getCocClanLink(c.tag)})"
            }

            interaction.respondPublic {
                embed {
                    title =
                        "${JimbotStorage.emojiMap["confetti"]} Clan Roles Assigned ${JimbotStorage.emojiMap["confetti"]}"
                    description = "${member.mention} Has Joined The Family Clan Successfully."
                    color = Color(0x478500)
                    field {
                        name = "Accounts In Clans"
                        value = p2cString
                    }
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }

            validChannel?.edit { applyTag(Snowflake(tagList["comp"]!!)) }

            val memLog = interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(channelsList["memLog"]!!))
            memLog?.createEmbed {
                title =
                    "${JimbotStorage.emojiMap["confetti"]} ${member.nickname} Joined Family Clan ${JimbotStorage.emojiMap["confetti"]}"
                color = Color(0x478500)
                field {
                    name = "Accounts In Clans"
                    value = p2cString
                }
                timestamp = Clock.System.now()
                authorFooter()
            }
        }
    }

    suspend fun GuildChatInputCommandInteractionCreateEvent.sendError(desc: String) {
        interaction.respondEphemeral {
            embed {
                title = "${JimbotStorage.emojiMap["redcross"]} Failed ${JimbotStorage.emojiMap["redcross"]}"
                color = Color(0x850322)
                description = desc
                timestamp = Clock.System.now()
            }
        }
    }
}

suspend fun getPlayerToClanList(userId: ULong): List<Pair<Player, ClanDTO>> {
    val us by inject<UserService>(UserService::class.java)
    val cApi by inject<ClashAPI>(ClashAPI::class.java)

    val dbUser = us.getUserById(userId) ?: return emptyList()
    val players = dbUser.players.map { cApi.getPlayer(it.id) }
    return players.mapNotNull { p ->
        JimbotStorage.clansList.firstOrNull { it.tag.equals(p.clan?.tag, ignoreCase = true) }?.let { p to it }
    }
}
