package dev.kimchi64.kimchiCore.domain.money

import kotlin.test.Test
import kotlin.test.assertEquals

class DollarTest {
    @Test
    fun `amounts are prefixed with a dollar sign`() {
        assertEquals("$0", 0uL.toDollarString())
        assertEquals("$999", 999uL.toDollarString())
    }

    @Test
    fun `thousands are separated by commas`() {
        assertEquals("$1,000", 1000uL.toDollarString())
        assertEquals("$1,234,567", 1234567uL.toDollarString())
    }

    @Test
    fun `amounts above the signed range stay positive`() {
        assertEquals("$18,446,744,073,709,551,615", ULong.MAX_VALUE.toDollarString())
    }
}
