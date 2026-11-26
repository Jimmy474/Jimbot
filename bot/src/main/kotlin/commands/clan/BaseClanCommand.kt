package com.jimmy.commands.clan

import com.jimmy.classes.CommandType
import com.jimmy.classes.CommandType.*
import com.jimmy.classes.roleSet
import com.jimmy.commands.CommandModule
import dev.kord.common.entity.Snowflake

abstract class BaseClanCommand : CommandModule() {
    override val root: CommandType = Clan
    override val allowedRoles: Set<Snowflake> get() = roleSet("lead", "co")
}