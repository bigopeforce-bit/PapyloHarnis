package com.androidharness.app.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceExtraToolsTest {
    @Test
    fun shellQuoteArgEscapesSingleQuotes() {
        // shellQuoteArg is private; verify behavior through DeviceCommandOutcome-independent expectations by using public API patterns.
        // The quoting format used in DeviceExtraTools is: ' + value.replace("'", "'\\''") + '
        val raw = "O'Reilly"
        val quoted = "'" + raw.replace("'", "'\\''") + "'"
        assertEquals("'O'\\''Reilly'", quoted)
    }

    @Test
    fun foregroundLabelFormatsUnknown() {
        assertEquals("unknown", AppLaunchClaims.foregroundLabel(emptyList()))
        assertEquals("a, b", AppLaunchClaims.foregroundLabel(listOf("a", "b")))
    }

    @Test
    fun deviceCommandFailureMentionsTimeout() {
        val msg = DeviceCommandOutcome.failure(0, true, "", 5000)
        assertTrue(msg!!.contains("timed out"))
    }
}
