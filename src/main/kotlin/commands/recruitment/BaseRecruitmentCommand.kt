package com.jimmy.commands.recruitment

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BaseRecruitmentCommand : CommandModule() {
    override val root: CommandType = Recruitment
    override val allowedRoles: Set<Snowflake> = roleSet("gate")
}