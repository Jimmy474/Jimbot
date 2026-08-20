package com.jimmy.commands.sync

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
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
            val response = interaction.deferPublicResponse()
            val user = interaction.command.members[ArgumentType.User.n] ?: return
            val remove = interaction.command.booleans["remove"] ?: false
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val clanInfo = JimbotStorage.clansMap[clanTag] ?: return

            if (remove) {
                user.roleIds.find { it.value == clanInfo.repRole }?.let {
                    user.removeRole(it)
                    manageRoleGroupSeparators(user.asMember(), "Rep")
                }
                response.respond {
                    embed {
                        title = "${JimbotStorage.emojiMap["redcross"]} Representative Removed"
                        color = Color(0xFF6161)
                        description = "${user.mention} Is No Longer A Representative Of Any Clan."
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            } else {
                user.addRole(Snowflake(roleAliasMap["repLns"]!!.id))
                user.addRole(Snowflake(clanInfo.repRole))

                response.respond {
                    embed {
                        title = "${JimbotStorage.emojiMap["greentick"]} Representative Created"
                        color = Color(0x7EFF61)
                        description = "${user.mention} Is Now A Representative Of Clan ${clanInfo.mention}"
                        timestamp = Clock.System.now()
                        authorFooter()
                    }
                }
            }
        }
    }
}