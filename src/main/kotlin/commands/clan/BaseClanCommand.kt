package com.jimmy.commands.clan

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BaseClanCommand : CommandModule() {
    override val root: CommandType = Clan
    override val allowedRoles: Set<Snowflake> = roleSet("lead", "co")
}