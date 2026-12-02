package com.mirac.namazvakti.notify

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CountdownIconFactoryTest {
    private val factory = CountdownIconFactory(density = 3f)

    @Test
    fun `bitmap is 24dp ARGB_8888`() {
        val b = factory.render(7)
        assertEquals(72, b.width)
        assertEquals(72, b.height)
        assertEquals(Bitmap.Config.ARGB_8888, b.config)
    }

    @Test
    fun `single digits are drawn larger than double digits and both fit`() {
        val one = factory.fitTextSize("7", 72f)
        val two = factory.fitTextSize("59", 72f)
        assertTrue("one=$one two=$two", one > two)
        for (v in listOf(1, 9, 10, 59)) {
            val b = factory.render(v)
            val (minX, maxX) = inkColumns(b)
            assertTrue("$v ink $minX..$maxX inside", minX >= 0 && maxX < b.width)
            assertTrue("$v drew something", maxX > minX)
        }
    }

    @Test
    fun `digits are opaque white`() {
        val b = factory.render(5)
        var maxAlpha = 0
        for (x in 0 until b.width) for (y in 0 until b.height) {
            val c = b.getPixel(x, y)
            val a = c ushr 24
            if (a > maxAlpha) maxAlpha = a
            if (a == 255) assertEquals(0xFFFFFF, c and 0xFFFFFF)
        }
        assertEquals(255, maxAlpha)
    }

    @Test
    fun `icons are cached`() {
        assertSame(factory.icon(42), factory.icon(42))
    }

    private fun inkColumns(b: Bitmap): Pair<Int, Int> {
        var min = Int.MAX_VALUE
        var max = -1
        for (x in 0 until b.width) for (y in 0 until b.height) {
            if (b.getPixel(x, y) ushr 24 > 0) {
                min = minOf(min, x)
                max = maxOf(max, x)
            }
        }
        return min to max
    }
}
