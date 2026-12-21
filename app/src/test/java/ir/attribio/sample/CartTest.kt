package ir.attribio.sample

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CartTest {
    @Test
    fun sumsQuantities(): Unit {
        assertEquals(2 * CATALOG[0].priceCents + CATALOG[2].priceCents, cartTotal(intArrayOf(2, 0, 1, 0)))
    }

    @Test
    fun emptyCartHasNoOrder(): Unit {
        assertNull(takeOrder(IntArray(CATALOG.size)))
    }

    @Test
    fun maximumQuantitiesHaveCorrectTotal(): Unit {
        assertEquals(CATALOG.sumOf { it.priceCents } * 99, cartTotal(IntArray(CATALOG.size) { 99 }))
    }

    @Test
    fun successfulCheckoutClearsCartAndRejectsDuplicate(): Unit {
        val quantities: IntArray = intArrayOf(1, 0, 0, 0)
        assertEquals(CATALOG[0].priceCents, takeOrder(quantities))
        assertArrayEquals(intArrayOf(0, 0, 0, 0), quantities)
        assertNull(takeOrder(quantities))
    }
}
