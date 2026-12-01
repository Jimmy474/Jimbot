package com.jimmy.commands.leadership

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.channelsList
import com.jimmy.classes.roleAliasMap
import com.jimmy.commands.SlashCommandContext
import com.jimmy.commands.management.fullAccess
import com.jimmy.getRandomColor
import com.jimmy.manageRoleGroupSeparators
import dev.kord.common.Color
import dev.kord.common.entity.OverwriteType
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.channel.createTextChannel
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.Category
import dev.kord.rest.builder.channel.PermissionOverwriteBuilder
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Staff : BaseLeadershipCommand() {
    override val description: String = "Assigns Or Removes The Staff Role Of Selected Clan From The User."
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.User, false),
        Argument(ArgumentType.Clan, false),
        Argument(ArgumentType.Bool, name = "remove")
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val user = interaction.command.members[ArgumentType.User.n] ?: return
            val remove = interaction.command.booleans["remove"] ?: false
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val clanInfo = JimbotStorage.clansMap[clanTag] ?: return
            if (remove) {
                user.roleIds.find { it.value == clanInfo.trackedIds.staffRole }?.let {
                    user.removeRole(it)
                    manageRoleGroupSeparators(user.asMember(), "Staff")
                }
                response.respond {
                    embed {
                        title = "${JimbotStorage.emojiMap["redcross"]} Staff Removed"
                        color = Color(0xFF6161)
                        description = "${user.mention} Is No Longer A Staff Of Any Clan."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
                interaction.guild.getChannelOfOrNull<Category>(Snowflake(channelsList["staffCat"]!!))?.let {
                    it.channels.collect { channel ->
                        if (channel.name == user.username) {
                            channel.delete()
                        }
                    }
                }
            } else {
                user.addRole(Snowflake(roleAliasMap["stfLns"]!!.id))
                user.addRole(Snowflake(clanInfo.trackedIds.staffRole))
                interaction.guild.getChannelOfOrNull<Category>(Snowflake(channelsList["staffCat"]!!))?.let {
                    val channel = it.createTextChannel(user.username) {
                        reason = "Staff Channel Creation"
                        parentId = it.id
                        topic = "Staff Channel For ${user.nickname}"
                        addOverwrite(PermissionOverwriteBuilder(OverwriteType.Role, interaction.guildId).apply {
                            denied += Permission.ViewChannel
                        }.toOverwrite())
                        fullAccess(roleAliasMap["lead"]!!.sf)
                        fullAccess(user.id, OverwriteType.Member)
                    }
                    channel.createEmbed {
                        title = "New Staff Channel"
                        description =
                            "This is a personal staff channel for ${user.mention}, only you and the leadership can see this channel. feel free to ask anything staff related here."
                        color = getRandomColor()
                        authorFooter()
                    }
                }

                response.respond {
                    embed {
                        title = "${JimbotStorage.emojiMap["greentick"]} Staff Created"
                        color = Color(0x7EFF61)
                        description = "${user.mention} Is Now A Staff Of Clan ${clanInfo.mention}"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }
}