package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import com.jimmy.database.UserService
import com.jimmy.updateMemberRoleGroup
import com.jimmy.withPrefix
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class ChangeLeader : BaseManagementCommand() {

    override val description: String = "Changes Leader Of The Selected Clan."
    override val arguments: List<Argument> = listOf(
        Argument(User, false, "leader"),
        Argument(ClanTag, false, "clan_tag"),
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferEphemeralResponse()
            val clanService by inject<ClanService>(ClanService::class.java)
            val userService by inject<UserService>(UserService::class.java)

            val user = interaction.command.users["leader"] ?: return
            val clanTag = interaction.command.strings["clan_tag"]?.withPrefix("#") ?: return

            clanService.updateLeader(user.id.value, clanTag)?.let { (clan, oldUser) ->

                if (!userService.isStillALeader(oldUser.id)) {
                    updateMemberRoleGroup(interaction.guild.getMember(Snowflake(oldUser.id)), "co", "Leadership")
                }
                updateMemberRoleGroup(interaction.guild.getMember(user.id), "lead", "Leadership")

                JimbotStorage.refreshClansList()
                response.respond {
                    content = "Leader Changed Successfully, New Leader Of ${clan.name} Is ${user.mention}"
                }
                log.info("Leader Changed Of ${clan.name} : ${user.id.value} [${interaction.user.id.value}]")

                interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(clan.announcementChannel))?.createEmbed {
                    description = JimbotStorage.data.leadershipChange
                        .replace("{leader}", user.mention)
                        .replace("{oldLeader}", oldUser.mention)
                        .replace("{clanName}", clan.name)
                    color = Color(0xFFA600)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            } ?: response.respond { content = "Something Went Wrong" }
        }
    }
}