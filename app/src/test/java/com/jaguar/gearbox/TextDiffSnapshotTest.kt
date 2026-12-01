package com.jaguar.gearbox

import com.jaguar.gearbox.data.ToolAutomaticMemory
import com.jaguar.gearbox.data.ToolMemoryPolicy
import com.jaguar.gearbox.data.ToolMemorySettings
import com.jaguar.gearbox.data.parseTextDiffSnapshot
import com.jaguar.gearbox.data.validTextDiffMode
import com.jaguar.gearbox.logic.TextDiffMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextDiffSnapshotTest {
    @Test
    fun rawTextIncludingLineEndingsIsPreservedAndEmptyInputIsValid() {
        val inputs = mapOf("firstText" to " a\r\nb\r", "secondText" to "")
        assertEquals(inputs, parseTextDiffSnapshot(inputs)!!.toInputs())
        assertNotNull(parseTextDiffSnapshot(mapOf("firstText" to "", "secondText" to "")))
    }

    @Test
    fun strictSchemaAndComputationalBoundsFailClosed() {
        val valid = mapOf("firstText" to "a", "secondText" to "b")
        assertNull(parseTextDiffSnapshot(valid - "firstText"))
        assertNull(parseTextDiffSnapshot(valid + ("mode" to "unsafe")))
        assertNotNull(parseTextDiffSnapshot(valid + ("firstText" to "a".repeat(16000))))
        assertNull(parseTextDiffSnapshot(valid + ("firstText" to "a".repeat(16001))))
        assertNotNull(parseTextDiffSnapshot(valid + ("secondText" to "\n".repeat(199))))
        assertNull(parseTextDiffSnapshot(valid + ("secondText" to "\n".repeat(200))))
    }

    @Test
    fun comparisonModesRoundTripRawInputsAndLegacyKeyPresence() {
        val legacy = mapOf("firstText" to " a\r\n", "secondText" to "a\n")
        val old = parseTextDiffSnapshot(legacy)!!
        assertEquals(TextDiffMode.EXACT, old.mode)
        assertFalse(old.includesMode)
        assertEquals(legacy, old.toInputs())
        TextDiffMode.entries.forEach { mode ->
            val inputs = legacy + ("mode" to mode.name)
            val snapshot = parseTextDiffSnapshot(inputs)!!
            assertEquals(mode, snapshot.mode)
            assertTrue(snapshot.includesMode)
            assertEquals(inputs, snapshot.toInputs())
        }
        assertNull(parseTextDiffSnapshot(legacy + ("mode" to "exact")))
        assertTrue(validTextDiffMode(mapOf("mode" to "IGNORE_ASCII_WHITESPACE")))
        assertTrue(validTextDiffMode(emptyMap()))
        assertFalse(validTextDiffMode(legacy + ("mode" to "EXACT")))
        assertFalse(validTextDiffMode(mapOf("mode" to "unknown")))
    }

    @Test
    fun computationallyValidLongDiffDoesNotWeakenStorageLimits() {
        val inputs = mapOf("firstText" to "a".repeat(5000), "secondText" to "b")
        assertNotNull(parseTextDiffSnapshot(inputs))
        assertFalse(ToolMemoryPolicy.validRecord(inputs, "result"))
    }

    @Test
    fun automaticCaptureRequiresBothGlobalAndSpecificConsentAndModesCannotStoreText() {
        val route = "tool/text_diff"
        assertTrue(ToolMemoryPolicy.isSensitiveTextRoute(route))
        val global = ToolMemorySettings(historyEnabled = true, rememberResults = true)
        assertFalse(global.permitsHistory(route))
        assertFalse(global.permitsResult(route))
        val consent =
            mapOf(route to ToolAutomaticMemory(historyEnabled = true, rememberResults = true))
        assertFalse(ToolMemorySettings(automaticMemory = consent).permitsHistory(route))
        assertTrue(global.copy(automaticMemory = consent).permitsHistory(route))
        assertTrue(global.copy(automaticMemory = consent).permitsResult(route))
        assertFalse(ToolMemoryPolicy.validMode(route, mapOf("firstText" to "private")))
        assertTrue(ToolMemoryPolicy.validMode(route, emptyMap()))
    }
}
