package com.jimmy.commands

import generated.GeneratedCommands
import kotlin.test.Test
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
    fun testCommandRouterModules() {
        val modules = CommandRouter.modules
        assertTrue(modules.isNotEmpty(), "CommandRouter.modules should be populated")
        val applyCommand = modules["recruitment:apply"]
        assertNotNull(applyCommand, "Apply command should be present in router modules")
    }
}
