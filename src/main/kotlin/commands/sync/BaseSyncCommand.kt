package com.jimmy.commands.sync

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BaseSyncCommand : CommandModule() {
    override val root: CommandType = Sync
    override val allowedRoles: Set<Snowflake> = roleSet("lead")
}

