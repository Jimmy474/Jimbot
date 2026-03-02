package com.jimmy.commands.sync

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class RepCommand : BaseSyncCommand() {
    override val sub: SubCommandType = Rep
    override val arguments: List<Argument> = listOf(
        Argument(ArgumentType.User, false),
        Argument(ArgumentType.Clan, false),
        Argument(ArgumentType.Bool, name = "remove")
    )

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val user = interaction.command.members[ArgumentType.User.n] ?: return
            val remove = interaction.command.booleans["remove"] ?: false
            val clanName = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val clanInfo =
                JimbotStorage.clansMap.firstNotNullOfOrNull { if (it.value.name == clanName) it else null } ?: return

            if (remove) {
                user.roleIds.find { it.value == clanInfo.value.repRole }?.let {
                    user.removeRole(it)
                    manageRoleGroupSeparators(user.asMember(), "Rep")
                }
                interaction.respondPublic {
                    embed {
                        title = "${emojiMap["redcross"]} Representative Removed"
                        color = Color(0xFF6161)
                        description = "${user.mention} Is No Longer A Representative Of Any Clan."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            } else {
                user.addRole(Snowflake(roleAliasMap["repLns"]!!.id))
                user.addRole(Snowflake(clanInfo.value.repRole))

                interaction.respondPublic {
                    embed {
                        title = "${emojiMap["greentick"]} Representative Created"
                        color = Color(0x7EFF61)
                        description = "${user.mention} Is Now A Representative Of Clan <@&${clanInfo.value.mainRole}>"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }
}