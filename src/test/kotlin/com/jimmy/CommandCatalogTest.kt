package com.jimmy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommandCatalogTest {

    @Test
    fun `top level command groups are unique`() {
        val names = topCommands.map { it.commandType.n }
        assertEquals(names.size, names.toSet().size, "Duplicate top-level command names found")
    }

    @Test
    fun `subcommands are globally unique`() {
        val subNames = topCommands.flatMap { it.commands }.map { it.subCommandType.n }
        assertEquals(subNames.size, subNames.toSet().size, "Duplicate subcommand names found across groups")
    }

    @Test
    fun `every command group has at least one subcommand`() {
        topCommands.forEach { group ->
            assertTrue(group.commands.isNotEmpty(), "${group.commandType} should have at least one subcommand")
        }
    }

    @Test
    fun `every subcommand has non-empty description and command syntax`() {
        topCommands.flatMap { it.commands }.forEach { sub ->
            assertTrue(sub.description.isNotBlank(), "${sub.subCommandType} description should not be blank")
            assertTrue(sub.getCommand().startsWith("/"), "${sub.subCommandType} command should start with '/'")
            assertTrue(sub.syntax.startsWith(sub.getCommand()), "${sub.subCommandType} syntax should start with command name")
        }
    }

    @Test
    fun `arguments have valid and unique names per subcommand`() {
        topCommands.flatMap { it.commands }.forEach { sub ->
            val argNames = sub.arguments.map { it.name }
            assertEquals(argNames.size, argNames.toSet().size, "${sub.subCommandType} has duplicate argument names")

            sub.arguments.forEach { arg ->
                assertTrue(arg.name.isNotBlank(), "${sub.subCommandType} has blank argument name")
                if (arg.optional) {
                    assertTrue(arg.syntax.startsWith("["), "Optional args should be wrapped in []")
                    assertTrue(arg.syntax.endsWith("]"), "Optional args should be wrapped in []")
                } else {
                    assertFalse(arg.syntax.startsWith("["), "Required args should not be wrapped in []")
                }
            }
        }
    }

    @Test
    fun `all referenced validator roles resolve to configured role ids`() {
        val unresolved = mutableListOf<String>()

        topCommands.forEach { group ->
            group.validators.forEachIndexed { i, validator ->
                if (validator.type == ValidatorType.Role && validator.flakes.isEmpty()) {
                    unresolved.add("${group.commandType}#group-validator-$i")
                }
            }

            group.commands.forEach { sub ->
                sub.subValidators.forEachIndexed { i, validator ->
                    if (validator.type == ValidatorType.Role && validator.flakes.isEmpty()) {
                        unresolved.add("${group.commandType}/${sub.subCommandType}#sub-validator-$i")
                    }
                }
            }
        }

        assertTrue(unresolved.isEmpty(), "Unresolved role aliases in validators: ${unresolved.joinToString()}")
    }

    @Test
    fun `every subcommand enum used in topCommands exists exactly once`() {
        val allTypes = SubCommandType.entries.associateWith { 0 }.toMutableMap()

        topCommands.flatMap { it.commands }.forEach { sub ->
            allTypes[sub.subCommandType] = allTypes.getValue(sub.subCommandType) + 1
        }

        val missing = allTypes.filterValues { it == 0 }.keys
        assertTrue(missing.isEmpty(), "SubCommandType values not included in topCommands: ${missing.joinToString()}")

        val duplicated = allTypes.filterValues { it > 1 }
        assertTrue(duplicated.isEmpty(), "SubCommandType values duplicated in topCommands: $duplicated")
    }

    @Test
    fun `command argument metadata can be rendered for help output`() {
        topCommands.flatMap { it.commands }.forEach { sub ->
            sub.arguments.forEach { arg ->
                val rendered = "${arg.type.name}:${arg.type.description}:${arg.type.exs.joinToString()}"
                assertNotNull(rendered)
                assertTrue(rendered.isNotBlank())
            }
        }
    }
}
