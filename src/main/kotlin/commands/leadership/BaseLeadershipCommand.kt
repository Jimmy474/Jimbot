package com.jimmy.commands.leadership

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BaseLeadershipCommand : CommandModule() {
    override val root: CommandType = Leadership
    override val allowedRoles: Set<Snowflake> = roleSet("lead")
}