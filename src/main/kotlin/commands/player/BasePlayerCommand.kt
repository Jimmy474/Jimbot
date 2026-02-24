package com.jimmy.commands.player

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BasePlayerCommand : CommandModule() {
    override val root: CommandType = Player
    override val allowedRoles: Set<Snowflake> = roleSet("lead", "co")
}

