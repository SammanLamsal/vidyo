package com.poggymane.vidyo.data.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class NaturalOrderComparatorTest {

    private fun sorted(vararg names: String) = names.sortedWith(NaturalOrderComparator)

    @Test
    fun `numbers are compared by value`() {
        assertEquals(
            listOf("Episode 2", "Episode 10", "Episode 100"),
            sorted("Episode 10", "Episode 100", "Episode 2"),
        )
    }

    @Test
    fun `comparison ignores case`() {
        assertEquals(listOf("alpha", "Beta", "gamma"), sorted("gamma", "Beta", "alpha"))
    }

    @Test
    fun `leading zeros do not affect numeric order`() {
        assertEquals(listOf("S01E02", "S01E10"), sorted("S01E10", "S01E02"))
    }

    @Test
    fun `shorter prefix sorts first`() {
        assertEquals(listOf("Movie", "Movie 2"), sorted("Movie 2", "Movie"))
    }
}
