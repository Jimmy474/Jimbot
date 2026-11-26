package com.jimmy.commands.recruitment

import com.jimmy.classes.CommandType
import com.jimmy.classes.CommandType.*
import com.jimmy.classes.roleSet
import com.jimmy.commands.CommandModule
import dev.kord.common.entity.Snowflake

abstract class BaseRecruitmentCommand : CommandModule() {
    override val root: CommandType = Recruitment
    override val allowedRoles: Set<Snowflake> get() = roleSet("gate")
}