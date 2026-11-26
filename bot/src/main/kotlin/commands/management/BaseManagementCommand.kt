package com.jimmy.commands.management

import com.jimmy.classes.CommandType
import com.jimmy.classes.CommandType.*
import com.jimmy.classes.roleSet
import com.jimmy.commands.CommandModule
import dev.kord.common.entity.Snowflake

abstract class BaseManagementCommand : CommandModule() {
    override val root: CommandType = Management
    override val allowedRoles: Set<Snowflake> get() = roleSet("tLead")
}