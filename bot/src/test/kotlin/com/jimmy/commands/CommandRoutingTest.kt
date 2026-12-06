package com.jimmy.commands

import generated.ButtonIds
import generated.GeneratedCommands
import generated.ModalIds
import kotlin.test.*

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
        assertTrue(buttonMap.containsKey(ButtonIds.Temp.RUN), "Should contain TempRun button handler")
        assertTrue(buttonMap.containsKey(ButtonIds.Temp.DELETE), "Should contain TempDelete button handler")
    }

    @Test
    fun buttonIdsResolveToGeneratedValuesAndUnknownIdsRemainUsable() {
        assertEquals(ButtonIds.Temp.RUN, CommandRouter.resolveButtonId("temp_run"))

        val unknownButtonId = CommandRouter.resolveButtonId("unregistered_button")
        assertEquals("unregistered_button", unknownButtonId.id)
        assertNull(GeneratedCommands.byButtonId[unknownButtonId])
    }

    @Test
    fun testGeneratedCommandsModalAndReactionMaps() {
        assertNotNull(GeneratedCommands.byModalId, "byModalId map should be initialized")
        assertNotNull(GeneratedCommands.byReactionEmoji, "byReactionEmoji map should be initialized")
        assertTrue(GeneratedCommands.byModalId.containsKey(ModalIds.ExitConfirmation))
    }

    @Test
    fun modalIdsResolveAndExtraDataIsPreserved() {
        assertEquals(ModalIds.ExitConfirmation, CommandRouter.resolveModalId("exit_confirmation"))
        assertNull(CommandRouter.resolveModalId("unregistered_modal"))
        assertEquals(
            "exit_confirmation" to "player:123",
            CommandRouter.parseModalId("exit_confirmation[player:123]")
        )
        assertEquals(
            "exit_confirmation" to null,
            CommandRouter.parseModalId("exit_confirmation")
        )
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
            "recruitment:approve" to false,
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
        assertTrue(buttonMap.containsKey(ButtonIds.ExitConfirmation.OPEN_MODAL))
        assertTrue(buttonMap.containsKey(ButtonIds.ClanModify.OPEN_MODAL))
    }

    @Test
    fun testCommandRouterModules() {
        val modules = CommandRouter.modules
        assertTrue(modules.isNotEmpty(), "CommandRouter.modules should be populated")
        val applyCommand = modules["recruitment:apply"]
        assertNotNull(applyCommand, "Apply command should be present in router modules")
    }
}
