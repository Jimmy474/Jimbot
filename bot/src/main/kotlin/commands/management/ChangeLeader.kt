package com.jimmy.commands.management

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType.Clan
import com.jimmy.classes.ArgumentType.User
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import com.jimmy.updateMemberRoleGroup
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.channel.TextChannel
import org.koin.java.KoinJavaComponent.inject
import kotlin.time.Clock

@SlashCommand
class ChangeLeader : BaseManagementCommand() {

    override val description: String = "Changes Leader Of The Selected Clan."
    override val arguments: List<Argument> = listOf(
        Argument(User, false, "leader"),
        Argument(Clan, false),
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanService by inject<ClanService>(ClanService::class.java)

            val user = interaction.command.users["leader"] ?: return
            val clanTag = interaction.command.strings[Clan.n] ?: return

            clanService.updateLeader(user.id.value, clanTag)?.let { [clan, oldUser] ->
                val newLeader = interaction.guild.getMember(user.id)
                val oldLeader = interaction.guild.getMember(Snowflake(oldUser.id))

                updateMemberRoleGroup(newLeader, "lead", "Leadership", false)
                updateMemberRoleGroup(oldLeader, null, "Leadership", false)

                JimbotStorage.refreshClansList()

                interaction.respondPublic {
                    content =
                        "Leader Changed Successfully.\nNew Leader : ${user.mention}\nOld Leader : <@${oldUser.id}>\nClan : **${clan.name}**"
                }

                val stfChan = interaction.guild.getChannelOfOrNull<TextChannel>(Snowflake(clan.staffChannel))
                stfChan?.createEmbed {
                    title =
                        "${JimbotStorage.emojiMap["crown"]} Leadership Handover : **${clan.name}** ${JimbotStorage.emojiMap["crown"]}"
                    description = JimbotStorage.data.leadershipChange.replace("[1]", user.mention)
                        .replace("[2]", "<@${oldUser.id}>").replace("[3]", clan.name)
                    color = Color(0x478500)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            } ?: run {
                interaction.respondPublic {
                    content = "Clan Or User Not Found"
                }
            }
        }
    }
}
