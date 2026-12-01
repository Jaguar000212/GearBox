package com.jaguar.gearbox

import com.jaguar.gearbox.data.ToolMemoryPolicy
import com.jaguar.gearbox.data.canRestoreToolSnapshot
import com.jaguar.gearbox.sensors.PITCH_WINDOW_SAMPLES
import com.jaguar.gearbox.sensors.detectPitch
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

class PitchDetectionTest {
    private fun tone(f: Double, amplitude: Double = 12000.0, phase: Double = 0.0) =
        ShortArray(PITCH_WINDOW_SAMPLES) {
            (sin(2 * PI * f * it / 16000 + phase) * amplitude).roundToInt().toShort()
        }

    @Test
    fun tonesAndNumericalEndpoints() {
        for (f in listOf(65.0, 80.0, 110.0, 220.0, 440.0, 880.0, 1000.0)) {
            val value = detectPitch(tone(f))
            assertNotNull("Missing $f", value)
            assertEquals(f, value!!.frequencyHz, f * 0.004)
            assertTrue(value.frequencyHz in 65.0..1000.0)
            assertTrue(value.confidence in 0.88..1.0)
        }
        assertEquals(65.0, detectPitch(tone(65.0))!!.frequencyHz, 0.001)
        assertEquals(1000.0, detectPitch(tone(1000.0))!!.frequencyHz, 0.001)
        assertEquals(69, detectPitch(tone(440.0))!!.noteNumber)
        assertEquals(25.0, detectPitch(tone(440.0 * 2.0.pow(25.0 / 1200)))!!.cents, 1.0)
    }

    @Test
    fun endpointQuantizationAcrossPhasesAndAmplitudes() {
        for (amplitude in listOf(250.0, 12000.0, 20000.0)) for (step in 0 until 16) {
            val phase = step * 2 * PI / 16
            for (frequency in listOf(65.0, 1000.0)) {
                val estimate = detectPitch(tone(frequency, amplitude, phase))
                assertNotNull("Missing $frequency amplitude=$amplitude phase=$phase", estimate)
                assertTrue(estimate!!.frequencyHz in 65.0..1000.0)
                assertEquals(frequency, estimate.frequencyHz, 0.01)
            }
            assertNull(detectPitch(tone(1001.0, amplitude, phase)))
        }
    }

    @Test
    fun unsuitableInputAndOutOfRange() {
        for (f in listOf(40.0, 64.0, 1001.0, 1500.0, 2000.0)) assertNull(
            "Accepted $f",
            detectPitch(tone(f))
        )
        assertNull(detectPitch(ShortArray(PITCH_WINDOW_SAMPLES)))
        assertNull(detectPitch(ShortArray(PITCH_WINDOW_SAMPLES) { 1000 }))
        assertNull(detectPitch(tone(440.0, 20.0)))
        val random = Random(123)
        assertNull(detectPitch(ShortArray(PITCH_WINDOW_SAMPLES) { (random.nextInt(24001) - 12000).toShort() }))
        assertNull(detectPitch(ShortArray(PITCH_WINDOW_SAMPLES) { if (it % 2 == 0) Short.MIN_VALUE else Short.MAX_VALUE }))
    }

    @Test
    fun cancellationSourceAndPrivacy() {
        val samples = tone(440.0);
        val original = samples.clone()
        detectPitch(samples); assertArrayEquals(original, samples)
        var checks = 0
        try {
            detectPitch(samples) { if (++checks == 2) throw IllegalStateException() }; fail()
        } catch (_: IllegalStateException) {
            assertEquals(2, checks)
        }
        assertFalse(ToolMemoryPolicy.permitsRoute("tool/pitch_tuner"))
        assertFalse(ToolMemoryPolicy.permitsModeRoute("tool/pitch_tuner"))
        assertFalse(canRestoreToolSnapshot("tool/pitch_tuner"))
    }
}
