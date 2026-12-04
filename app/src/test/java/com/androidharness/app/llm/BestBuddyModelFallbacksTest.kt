package com.androidharness.app.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BestBuddyModelFallbacksTest {
    @Test
    fun parseTrimsDedupesAndSkipsComments() {
        val raw = """
            # comment
            opencode/big-pickle
            opencode/gpt-5.5  
            opencode/big-pickle
              
            opencode/gpt-5.4-mini
        """.trimIndent()
        assertEquals(
            listOf("opencode/big-pickle", "opencode/gpt-5.5", "opencode/gpt-5.4-mini"),
            BestBuddyModelFallbacks.parse(raw),
        )
    }

    @Test
    fun parseEmpty() {
        assertEquals(emptyList<String>(), BestBuddyModelFallbacks.parse("\n# only\n  \n"))
    }

    @Test
    fun defaultIdsAndEntriesAreUsable() {
        assertTrue(BestBuddyModelFallbacks.DEFAULT_IDS.contains("opencode/big-pickle"))
        assertEquals(BestBuddyModelFallbacks.DEFAULT_IDS.size, BestBuddyModelFallbacks.DEFAULT_IDS.toSet().size)
        val entries = BestBuddyModelFallbacks.entries()
        assertEquals(BestBuddyModelFallbacks.DEFAULT_IDS.size, entries.size)
        assertTrue(entries.all { it.note == "OpenCode fallback" })
    }

    @Test
    fun bundledAssetMatchesDefaultIdsWhenPresent() {
        val candidates = listOf(
            File("src/main/assets/${BestBuddyModelFallbacks.ASSET_PATH}"),
            File("app/src/main/assets/${BestBuddyModelFallbacks.ASSET_PATH}"),
            File("../app/src/main/assets/${BestBuddyModelFallbacks.ASSET_PATH}"),
        )
        val asset = candidates.firstOrNull { it.isFile } ?: return
        assertEquals(BestBuddyModelFallbacks.DEFAULT_IDS, BestBuddyModelFallbacks.parse(asset.readText()))
    }
}
