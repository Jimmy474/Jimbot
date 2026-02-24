package com.jimmy.commands.leadership

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class StaffCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = Staff
    override val arguments: List<Argument> =
        listOf(Argument(ArgumentType.User, false), Argument(ArgumentType.Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            handleStaffCommand()
        }
    }
}

suspend fun GuildChatInputCommandInteractionCreateEvent.handleStaffCommand(add: Boolean = true) {
    val user = interaction.command.members[ArgumentType.User.n] ?: return

    if (add) {
        val clanName = interaction.command.strings[ArgumentType.Clan.n] ?: return
        val clanInfo =
            JimbotStorage.clansList.firstNotNullOfOrNull { if (it.value.name == clanName) it else null } ?: return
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
    } else {
        updateMemberRoleGroup(user, null, "Staff", true)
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