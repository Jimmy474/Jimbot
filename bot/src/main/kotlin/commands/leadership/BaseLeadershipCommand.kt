package com.jimmy.commands.leadership

import com.jimmy.classes.CommandType
import com.jimmy.classes.CommandType.*
import com.jimmy.classes.roleSet
import com.jimmy.commands.CommandModule
import dev.kord.common.entity.Snowflake

abstract class BaseLeadershipCommand : CommandModule() {
    override val root: CommandType = Leadership
    override val allowedRoles: Set<Snowflake> get() = roleSet("lead")
}