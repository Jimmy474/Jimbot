package com.jimmy.commands.help

import com.jimmy.CommandType
import com.jimmy.commands.CommandModule

abstract class BaseHelpCommand : CommandModule() {
    override val root: CommandType = Help
}