package com.cleaner.tiktokfollower

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CleanerSettingsTest {

    @Test
    fun `whitelistSet normalizes prefix, case, spaces, and invisible unicode`() {
        val settings = CleanerSettings(
            whitelistRaw = " @FR SPN, \u200FRara\u200B \n  sagitariyours  , followback_id "
        )
        val expected = setOf("fr spn", "rara", "sagitariyours", "followback_id")
        assertEquals(expected, settings.whitelistSet())
    }

    @Test
    fun `whitelistSet preserves emoji and non-latin characters`() {
        val settings = CleanerSettings(
            whitelistRaw = "Rara 🔥, さくら, أحمد"
        )
        val result = settings.whitelistSet()
        assertTrue(result.contains("rara 🔥"))
        assertTrue(result.contains("さくら"))
        assertTrue(result.contains("أحمد"))
    }

    @Test
    fun `usernameFilterList and custom keywords ignore blank entries`() {
        val settings = CleanerSettings(
            usernameFilterRaw = " bot , , @spam\n",
            customMoreKeywordsRaw = " Following , , Requested ",
            customRemoveKeywordsRaw = " Batal Mengikuti \n Unfollow "
        )
        assertEquals(listOf("bot", "spam"), settings.usernameFilterList())
        assertEquals(listOf("following", "requested"), settings.customMoreKeywords())
        assertEquals(listOf("batal mengikuti", "unfollow"), settings.customRemoveKeywords())
    }

    @Test
    fun `default settings use 125 session limit and 5 minute cooldown`() {
        val defaults = CleanerSettings()
        assertEquals(125, defaults.sessionLimit)
        assertEquals(5, defaults.cooldownMinutes)
        assertEquals(false, defaults.scanChecklistMode)
        assertEquals(false, defaults.rememberSkipped)
    }
}
