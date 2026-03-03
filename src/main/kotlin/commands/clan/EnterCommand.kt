package com.jimmy.commands.clan

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.UserService
import com.jimmy.database.emojiMap
import com.lycoon.clashapi.core.ClashAPI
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

class EnterCommand : BaseClanCommand() {
    override val sub: SubCommandType = Enter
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
            val cApi by inject<ClashAPI>(ClashAPI::class.java)

            val member = interaction.command.members[ArgumentType.User.n] ?: return
            val dbUser = us.getUserById(member.id.value)
            dbUser?.let {

                if (dbUser.tags.isEmpty()) {
                    sendError("${emojiMap["bullet"]} Member Has No Linked Accounts.\n${emojiMap["bullet"]} Approve Member First To Link An Account.")
                    return
                }

                val players = dbUser.tags.map { cApi.getPlayer(it) }
                val clans = JimbotStorage.clansMap.entries.filter { entry ->
                    entry.value.tag.uppercase() in players.mapNotNull { it.clan?.tag?.uppercase() }
                }.map { it.toPair() }

                if (clans.isEmpty()) {
                    sendError("${emojiMap["bullet"]} No Linked Account Of Player Is In Any Family Clan.")
                    return
                }

                updateMemberRoleGroup(member, null, "New", true)
                manageClanRoles(member, clans.map { it.first })
                val _ = us.joinClanUser(dbUser.id)

                manageClanNicknames(member, players)

                val p2cList = players.mapNotNull { p ->
                    val c = clans.firstOrNull { it.second.tag.equals(p.clan?.tag, ignoreCase = true) }?.second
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

                validChannel?.edit { applyTag(Snowflake(tagList["comp"]!!)) }

                val memLog = interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(channelsList["memLog"]!!))
                memLog?.createEmbed {
                    title = "${emojiMap["confetti"]} ${member.nickname} Joined Family Clan ${emojiMap["confetti"]}"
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

    suspend fun GuildChatInputCommandInteractionCreateEvent.sendError(desc: String) {
        interaction.respondEphemeral {
            embed {
                title = "${emojiMap["redcross"]} Failed ${emojiMap["redcross"]}"
                color = Color(0x850322)
                description = desc
                timestamp = Clock.System.now()
            }
        }
    }
}
