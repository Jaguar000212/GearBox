package com.jaguar.gearbox.logic

import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeTest {

    @Test
    fun `encodes non-empty text to a square matrix of the requested size`() {
        val matrix = generateQrMatrix("https://example.com", size = 256)
        assertNotNull(matrix)
        assertEquals(256, matrix!!.width)
        assertEquals(256, matrix.height)
    }

    @Test
    fun `matrix has at least some dark modules for real content`() {
        val matrix = generateQrMatrix("hello world")!!
        var darkCount = 0
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                if (matrix.get(x, y)) darkCount++
            }
        }
        assertTrue(darkCount > 0)
    }

    @Test
    fun `empty text returns null instead of encoding`() {
        assertNull(generateQrMatrix(""))
    }

    @Test
    fun `unicode and whitespace round trip without substitution`() {
        val text = "  नमस्ते 世界 👋  "
        val matrix = generateQrMatrix(text)!!
        val pixels = IntArray(matrix.width * matrix.height) { index ->
            if (matrix[index % matrix.width, index / matrix.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val bitmap =
            BinaryBitmap(HybridBinarizer(RGBLuminanceSource(matrix.width, matrix.height, pixels)))
        assertEquals(text, MultiFormatReader().decode(bitmap).text)
    }

    @Test
    fun `invalid size and excess payload fail gracefully`() {
        assertNull(generateQrMatrix("hello", size = 0))
        assertNull(generateQrMatrix("hello", size = -1))
        assertNull(generateQrMatrix("x".repeat(5000)))
    }

    @Test
    fun `payloads decode exactly across sizes with four module quiet zone`() {
        for (text in listOf(
            "https",
            "https://example.com/a?b=c",
            "  नमस्ते 世界 👋  ",
            "abc123 ".repeat(100)
        )) {
            for (size in listOf(256, 512)) {
                val matrix = generateQrMatrix(text, size)!!
                val pixels = IntArray(matrix.width * matrix.height) { i ->
                    if (matrix[i % matrix.width, i / matrix.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                }
                assertEquals(
                    text, MultiFormatReader().decode(
                        BinaryBitmap(
                            HybridBinarizer(
                                RGBLuminanceSource(matrix.width, matrix.height, pixels)
                            )
                        )
                    ).text
                )
                val start = matrix.topLeftOnBit!!
                var finderWidth = 0
                while (start[0] + finderWidth < matrix.width && matrix[start[0] + finderWidth, start[1]]) finderWidth++
                val moduleSize = finderWidth / 7
                assertTrue(start[0] >= 4 * moduleSize)
                assertTrue(start[1] >= 4 * moduleSize)
            }
        }
    }
}
