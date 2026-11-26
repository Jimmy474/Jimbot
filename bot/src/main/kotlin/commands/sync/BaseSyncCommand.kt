package com.jimmy.commands.sync

import com.jimmy.classes.CommandType
import com.jimmy.classes.CommandType.*
import com.jimmy.classes.roleSet
import com.jimmy.commands.CommandModule
import dev.kord.common.entity.Snowflake

abstract class BaseSyncCommand : CommandModule() {
    override val root: CommandType = Sync
    override val allowedRoles: Set<Snowflake> get() = roleSet("lead")
}

