package com.jimmy.commands.management

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule
import com.jimmy.roleSet
import dev.kord.common.entity.Snowflake

abstract class BaseManagementCommand : CommandModule() {
    override val root: CommandType = Management
    override val allowedRoles: Set<Snowflake> = roleSet("tLead")
}