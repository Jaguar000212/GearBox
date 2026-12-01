package com.jaguar.gearbox

import com.jaguar.gearbox.data.ToolAutomaticMemory
import com.jaguar.gearbox.data.ToolMemoryPolicy
import com.jaguar.gearbox.data.ToolMemorySettings
import com.jaguar.gearbox.data.canRestoreToolSnapshot
import com.jaguar.gearbox.sensors.SOUND_WINDOW_SAMPLES
import com.jaguar.gearbox.sensors.soundLevels
import com.jaguar.gearbox.sensors.soundMeterBarFraction
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundMeterTest {
    @Test
    fun silenceAndFullScaleAndHalfScale() {
        val silence = soundLevels(ShortArray(SOUND_WINDOW_SAMPLES))
        assertEquals(Double.NEGATIVE_INFINITY, silence.rmsDbfs, 0.0)
        assertEquals(Double.NEGATIVE_INFINITY, silence.peakDbfs, 0.0)
        assertEquals(
            0.0,
            soundLevels(ShortArray(SOUND_WINDOW_SAMPLES) { Short.MIN_VALUE }).rmsDbfs,
            0.0
        )
        val samples = ShortArray(SOUND_WINDOW_SAMPLES) { 16384 }
        val original = samples.clone()
        val level = soundLevels(samples)
        assertEquals(-6.020599913, level.rmsDbfs, 1e-8)
        assertEquals(level.rmsDbfs, level.peakDbfs, 0.0)
        assertArrayEquals(original, samples)
    }

    @Test
    fun visualSignalIsBoundedAndIncreasesTowardFullScale() {
        assertEquals(0f, soundMeterBarFraction(Double.NEGATIVE_INFINITY), 0f)
        assertEquals(0f, soundMeterBarFraction(-80.0), 0f)
        assertEquals(0.5f, soundMeterBarFraction(-30.0), 0f)
        assertEquals(1f, soundMeterBarFraction(0.0), 0f)
        assertEquals(1f, soundMeterBarFraction(5.0), 0f)
        assertEquals(0f, soundMeterBarFraction(Double.NaN), 0f)
        assertTrue(soundMeterBarFraction(-12.0) > soundMeterBarFraction(-24.0))
    }

    @Test
    fun noRetentionEvenWithExplicitOverrides() {
        val route = "tool/sound_level_meter"
        assertFalse(ToolMemoryPolicy.permitsRoute(route))
        assertFalse(ToolMemoryPolicy.permitsModeRoute(route))
        assertFalse(canRestoreToolSnapshot(route))
        val settings = ToolMemorySettings(
            historyEnabled = true, rememberResults = true,
            automaticMemory = mapOf(route to ToolAutomaticMemory(true, true))
        )
        assertFalse(settings.permitsHistory(route))
        assertFalse(settings.permitsResult(route))
    }
}
