package com.eszter.skiskiski.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnowPileTest {
    private val limits = bankLimits(columns = 120, seed = 1)

    private fun SnowPile.heights() = List(columns) { height(it) }

    private fun snowedOn(dots: Int) = SnowPile(limits).apply {
        val random = Random(3)
        repeat(dots) { land(random.nextInt(columns)) }
    }

    @Test
    fun `a bank is 2 to 4 deep with bare ends`() {
        assertEquals(listOf(0, 0, 2), limits.take(3))
        assertEquals(listOf(2, 0, 0), limits.takeLast(3))
        assertTrue(limits.drop(2).dropLast(2).all { it in 2..4 })
    }

    @Test
    fun `a ledge too narrow for snow stays bare`() {
        for (columns in 0..4) assertTrue(bankLimits(columns, seed = 1).all { it == 0 })
        assertFalse(SnowPile(bankLimits(3, seed = 1)).land(1))
    }

    @Test
    fun `fills up to its limits and no further`() {
        assertEquals(limits.toList(), snowedOn(20_000).heights())
    }

    @Test
    fun `every dot that lands is counted once`() {
        assertEquals(100, snowedOn(100).heights().sum())
    }

    @Test
    fun `rolls downhill instead of making a tower`() {
        val pile = SnowPile(IntArray(5) { 4 })
        repeat(3) { pile.land(2) }
        assertEquals(3, pile.heights().sum())
        assertTrue(pile.heights().max() <= 2)
    }

    @Test
    fun `shaking takes off the top dots and says where they were`() {
        val pile = snowedOn(200)
        val before = pile.heights()
        val loose = pile.shake(Random(5))
        assertTrue(loose.isNotEmpty())
        assertEquals(before.sum() - loose.size, pile.heights().sum())
        loose.forEach { assertEquals(before[it.column] - 1, it.row) }
    }

    @Test
    fun `a long shake clears it`() {
        val pile = snowedOn(20_000)
        val random = Random(5)
        repeat(40) { pile.shake(random) }
        assertEquals(0, pile.heights().sum())
        assertTrue(pile.shake(random).isEmpty())
    }

    @Test
    fun `comes back as it was saved`() {
        val pile = snowedOn(150)
        assertEquals(pile.heights(), SnowPile(limits, pile.encode()).heights())
    }

    @Test
    fun `saved snow is cut to fit a different ledge`() {
        assertEquals(listOf(0, 1, 2, 0), SnowPile(intArrayOf(0, 2, 2, 2), "519").heights())
        assertEquals(listOf(0, 2), SnowPile(intArrayOf(0, 2), "x9999").heights())
    }
}
