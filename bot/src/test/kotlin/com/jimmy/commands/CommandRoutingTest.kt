package com.jimmy.commands

import generated.GeneratedCommands
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommandRoutingTest {

    @Test
    fun testGeneratedCommandsSlashMap() {
        val slashMap = GeneratedCommands.bySlashName
        assertTrue(slashMap.isNotEmpty(), "GeneratedCommands.bySlashName should not be empty")
        assertTrue(slashMap.containsKey("recruitment:apply"), "Should contain recruitment:apply")
        assertTrue(slashMap.containsKey("management:temp"), "Should contain management:temp")
        assertTrue(slashMap.containsKey("clan:enter"), "Should contain clan:enter")
    }

    @Test
    fun testGeneratedCommandsButtonMap() {
        val buttonMap = GeneratedCommands.byButtonId
        assertTrue(buttonMap.containsKey("temp_run"), "Should contain TempRun button handler")
        assertTrue(buttonMap.containsKey("temp_delete"), "Should contain TempDelete button handler")
    }

    @Test
    fun testGeneratedCommandsModalAndReactionMaps() {
        assertNotNull(GeneratedCommands.byModalId, "byModalId map should be initialized")
        assertNotNull(GeneratedCommands.byReactionEmoji, "byReactionEmoji map should be initialized")
    }

    @Test
    fun databaseCommandsUseAutoDeferWithExpectedVisibility() {
        val expectedVisibility = mapOf(
            "clan:activitycheck" to false,
            "clan:enter" to false,
            "clan:exit" to true,
            "clan:refreshthroles" to false,
            "clan:validcheck" to false,
            "leadership:modifyclan" to true,
            "management:changeleader" to false,
            "management:debug" to false,
            "management:newclan" to true,
            "player:givepoints" to false,
            "player:link" to true,
            "player:profile" to false,
            "player:warweight" to true,
            "player:warweightlist" to false,
            "recruitment:approve" to true,
        )

        val descriptors = expectedVisibility.mapValues { [key, _] ->
            GeneratedCommands.descriptorsByKey[key]
        }

        assertTrue(descriptors.values.all { it != null }, "Every database-backed command should have a descriptor")
        assertTrue(descriptors.values.all { it!!.autoDefer }, "Every database-backed command should auto defer")
        assertEquals(expectedVisibility, descriptors.mapValues { [_, descriptor] -> descriptor!!.autoDeferEphemeral })
    }

    @Test
    fun databaseModalCommandsRegisterContinuationButtons() {
        val buttonMap = GeneratedCommands.byButtonId
        assertTrue(buttonMap.containsKey("exit_confirmation_open_modal"))
        assertTrue(buttonMap.containsKey("clan_modify_open_modal"))
    }

    @Test
    fun testCommandRouterModules() {
        val modules = CommandRouter.modules
        assertTrue(modules.isNotEmpty(), "CommandRouter.modules should be populated")
        val applyCommand = modules["recruitment:apply"]
        assertNotNull(applyCommand, "Apply command should be present in router modules")
    }
}
