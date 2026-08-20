package com.jimmy.commands.recruitment

import com.jimmy.*
import com.jimmy.commands.SlashCommandContext
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

class UnqualifyCommand : BaseRecruitmentCommand() {
    override val sub: SubCommandType = Unqualify
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.User, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferPublicResponse()
            val user = interaction.command.members[ArgumentType.User.n] ?: return
            user.roleIds.forEach {
                user.removeRole(it)
            }
            user.addRole(Snowflake(roleAliasMap["newLns"]!!.id))
            user.addRole(Snowflake(roleAliasMap["uqf"]!!.id))
            response.respond {
                embed {
                    title = "Member ${user.mention} Unqualified"
                    color = Color(0xFF5D5D)
                    timestamp = Clock.System.now()
                    authorFooter()
                }
            }
        }
    }
}

