package com.androidharness.app.llm

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
