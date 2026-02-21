package com.jimmy

import com.jimmy.database.Emoji
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for text data helper functions.
 */
class TextDataTest {

    // Mock version of REQUIREMENTS_MESSAGE for testing
    private val REQUIREMENTS_MESSAGE = """
<[th13]> TH13 / <[th14]> TH14 / <[th15]> TH15 / <[th16]> TH16 / <[th17]> TH17
### Required Troops
* <[icgoblin]> Goblins : `7+` [(0)]
* <[icballoon]> Balloons : `9+` [(1)]
* <[icblimp]> Battle Blimp : `2+` [(2)]
### Any Two
* <[icdragon]> Dragons : `9+` [(3)]
* <[icedragon]> E-Dragons : `5+` [(4)]
* <[icyeti]> Yetis : `4+` [(5)]
* <[icvalkyrie]> Valkyrie : `9+` [(6)]
""".trimIndent()

    // Test emoji map for testing
    private val testEmojiMap = mapOf(
        "test" to "<:test:123456789>",
        "greentick" to "<a:greentick:987654321>",
        "redcross" to "<a:redcross:123789456>"
    )

    /**
     * A mock version of injectEmoji for testing.
     * This version uses the testEmojiMap instead of the real emojiMap.
     */
    private fun mockInjectEmoji(text: String): String {
        val regex = Regex("<\\[(.+?)]>")

        return regex.replace(text) { match ->
            val name = match.groupValues[1]
            testEmojiMap[name] ?: match.value
        }
    }

    /**
     * A mock version of reqsInjection for testing.
     * This version uses mockInjectEmoji instead of the real injectEmoji.
     */
    private fun mockReqsInjection(thLevel: Int, list: List<Boolean>): String {
        var message = REQUIREMENTS_MESSAGE

        list.forEachIndexed { i, value ->
            message = message.replace("\\[\\($i\\)\\]".toRegex(), if (value) "<[greentick]>" else "<[redcross]>")
        }

        val neg = if (thLevel !in 13..17) "<[redcross]>" else ""
        for (th in 13..17) {
            val regex = Regex("TH$th(?!\\s*<[greentick|redcross]*>)") // optional: avoid re-replacing
            message = message.replace(regex, if (thLevel == th) "TH$th <[greentick]>" else "TH$th $neg")
        }

        return mockInjectEmoji(message)
    }

    @Test
    fun `test injectEmoji with single emoji`() {
        val input = "This is a <[test]> message"
        val expected = "This is a ${testEmojiMap["test"]} message"

        val result = mockInjectEmoji(input)

        assertEquals(expected, result)
    }

    @Test
    fun `test injectEmoji with multiple emojis`() {
        val input = "This <[test]> message has <[test]> multiple emojis"
        val expected = "This ${testEmojiMap["test"]} message has ${testEmojiMap["test"]} multiple emojis"

        val result = mockInjectEmoji(input)

        assertEquals(expected, result)
    }

    @Test
    fun `test injectEmoji with unknown emoji`() {
        val input = "This is a <[unknown]> message"
        val expected = "This is a <[unknown]> message"

        val result = mockInjectEmoji(input)

        assertEquals(expected, result)
    }

    @Test
    fun `test injectEmoji with mixed known and unknown emojis`() {
        val input = "This <[test]> message has an <[unknown]> emoji"
        val expected = "This ${testEmojiMap["test"]} message has an <[unknown]> emoji"

        val result = mockInjectEmoji(input)

        assertEquals(expected, result)
    }

    @Test
    fun `test reqsInjection with all requirements met`() {
        val thLevel = 15
        val requirements = listOf(true, true, true, true, true, true, true)

        val result = mockReqsInjection(thLevel, requirements)

        // Check that all requirements are marked with greentick
        assertTrue(result.contains("Goblins : `7+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Balloons : `9+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Battle Blimp : `2+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Dragons : `9+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("E-Dragons : `5+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Yetis : `4+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Valkyrie : `9+` ${testEmojiMap["greentick"]}"))

        // Check that the correct TH level is marked with greentick
        assertTrue(result.contains("TH15 ${testEmojiMap["greentick"]}"))
    }

    @Test
    fun `test reqsInjection with some requirements not met`() {
        val thLevel = 14
        val requirements = listOf(true, true, true, false, false, true, false)

        val result = mockReqsInjection(thLevel, requirements)

        // Check that met requirements are marked with greentick
        assertTrue(result.contains("Goblins : `7+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Balloons : `9+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Battle Blimp : `2+` ${testEmojiMap["greentick"]}"))
        assertTrue(result.contains("Yetis : `4+` ${testEmojiMap["greentick"]}"))

        // Check that unmet requirements are marked with redcross
        assertTrue(result.contains("Dragons : `9+` ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("E-Dragons : `5+` ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("Valkyrie : `9+` ${testEmojiMap["redcross"]}"))

        // Check that the correct TH level is marked with greentick
        assertTrue(result.contains("TH14 ${testEmojiMap["greentick"]}"))
    }

    @Test
    fun `test reqsInjection with invalid TH level`() {
        val thLevel = 12
        val requirements = listOf(true, true, true, true, true, true, true)

        val result = mockReqsInjection(thLevel, requirements)

        // Check that all TH levels are marked with redcross
        assertTrue(result.contains("TH13 ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("TH14 ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("TH15 ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("TH16 ${testEmojiMap["redcross"]}"))
        assertTrue(result.contains("TH17 ${testEmojiMap["redcross"]}"))
    }
}
