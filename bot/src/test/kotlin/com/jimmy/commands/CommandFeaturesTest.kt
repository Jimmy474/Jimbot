package com.jimmy.commands

import com.jimmy.annotations.CooldownType
import generated.GeneratedCommands
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommandFeaturesTest {

    @Test
    fun testGeneratedCommandsByCategory() {
        val byCategory = GeneratedCommands.byCategory
        assertTrue(byCategory.isNotEmpty(), "byCategory should not be empty")
        assertTrue(byCategory.containsKey("Clan"), "Should contain Clan category")
        assertTrue(byCategory.containsKey("Recruitment"), "Should contain Recruitment category")
        assertTrue(byCategory.containsKey("Management"), "Should contain Management category")
        assertTrue(byCategory.containsKey("Help"), "Should contain Help category")
        assertTrue(byCategory.containsKey("Player"), "Should contain Player category")

        val clanCommands = byCategory["Clan"]
        assertNotNull(clanCommands)
        assertTrue(clanCommands.any { it.name == "enter" })
        assertTrue(clanCommands.any { it.name == "exit" })
    }

    @Test
    fun testDescriptors() {
        val descriptors = GeneratedCommands.descriptors
        assertTrue(descriptors.isNotEmpty(), "descriptors list should not be empty")

        val applyDescriptor = GeneratedCommands.descriptorsByKey["recruitment:apply"]
        assertNotNull(applyDescriptor, "Descriptor for recruitment:apply should exist")
        assertEquals("recruitment", applyDescriptor.root)
        assertEquals("apply", applyDescriptor.sub)
        assertEquals("Recruitment", applyDescriptor.category)
    }

    @Test
    fun testCooldownManager() {
        CooldownManager.clear()
        val dummyId = dev.kord.common.entity.Snowflake(123456789L)

        val firstCheck = CooldownManager.checkCooldown(
            type = CooldownType.USER,
            targetId = dummyId,
            commandKey = "test:cmd",
            cooldownSeconds = 5L
        )
        assertTrue(firstCheck is CooldownResult.Allowed, "First command execution should be allowed")

        val secondCheck = CooldownManager.checkCooldown(
            type = CooldownType.USER,
            targetId = dummyId,
            commandKey = "test:cmd",
            cooldownSeconds = 5L
        )
        assertTrue(secondCheck is CooldownResult.OnCooldown, "Immediate second execution should be on cooldown")
        assertTrue(secondCheck.remainingSeconds > 0)

        CooldownManager.clear()
    }
}
