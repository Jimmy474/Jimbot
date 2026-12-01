package com.jimmy.commands.sync

import com.jimmy.JimbotStorage
import com.jimmy.annotations.SlashCommand
import com.jimmy.authorFooter
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.roleAliasMap
import com.jimmy.commands.SlashCommandContext
import com.jimmy.manageRoleGroupSeparators
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

@SlashCommand
class Rep : BaseSyncCommand() {

    override val description: String = "Assigns Or Removes selected Clan's Rep Role To The User."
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
                user.roleIds.find { it.value == clanInfo.trackedIds.repRole }?.let {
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
                user.addRole(Snowflake(clanInfo.trackedIds.repRole))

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