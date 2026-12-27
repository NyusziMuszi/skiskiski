package com.eszter.skiskiski.logic

import com.eszter.skiskiski.ui.DotIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DotPatternTest {

    @Test
    fun `every icon is a square of 11 or 20 dots`() {
        val icons = DotIcons::class.java.methods.filter { it.returnType == DotPattern::class.java }
        assertTrue(icons.size > 30)
        icons.forEach { method ->
            val icon = method.invoke(DotIcons) as DotPattern
            assertTrue(method.name, icon.height == 11 || icon.height == 20)
            icon.rows.forEach { row ->
                assertEquals(method.name, icon.height, row.length)
                assertTrue(method.name, row.all { it == '#' || it == 'o' || it == '.' })
            }
        }
    }

    @Test
    fun `circles look the same from every side`() {
        for (size in listOf(5, 7, 11, 15)) {
            for (circle in listOf(disc(size), ring(size))) {
                assertEquals(circle.rows, circle.mirrored().rows)
                assertEquals(circle.rows, circle.upsideDown().rows)
                assertEquals(circle.rows, circle.transposed().rows)
            }
        }
    }

    @Test
    fun `a ring is the outside of a disc`() {
        assertEquals(listOf("..###..", ".#####.", "#######", "#######", "#######", ".#####.", "..###.."), disc(7).rows)
        assertEquals(listOf("..###..", ".#...#.", "#.....#", "#.....#", "#.....#", ".#...#.", "..###.."), ring(7).rows)
    }

    @Test
    fun `buttons are outlined as pills and fields as boxes`() {
        assertEquals(
            listOf("..######..", ".#......#.", "#........#", "#........#", "#........#", ".#......#.", "..######.."),
            outline(10, 7).rows,
        )
        assertEquals(listOf("######", "#....#", "#....#", "######"), outline(6, 4, corner = 0f).rows)
    }
}
