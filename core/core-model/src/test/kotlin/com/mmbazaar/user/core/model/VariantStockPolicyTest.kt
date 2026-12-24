package com.mmbazaar.user.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class VariantStockPolicyTest {
    @Test
    fun fallsBackToBaseStockWhenVariantsAreAbsent() {
        assertEquals(7, VariantStockPolicy.availableStock(7, emptyMap()))
        assertEquals(0, VariantStockPolicy.availableStock(-2, emptyMap()))
    }

    @Test
    fun sumsNonNegativeVariantStockForUnspecifiedOptions() {
        assertEquals(7, VariantStockPolicy.availableStock(99, mapOf("S|Red" to 3, "M|Blue" to 4, "L|Black" to -2)))
    }

    @Test
    fun resolvesExactAndPartialVariantKeysInLegacyPriorityOrder() {
        val stock = mapOf("M|Red" to 2, "M|" to 4, "|Red" to 6, "|" to 8)
        assertEquals(2, VariantStockPolicy.availableStock(0, stock, "M", "Red"))
        assertEquals(4, VariantStockPolicy.availableStock(0, stock, "M", "Blue"))
        assertEquals(6, VariantStockPolicy.availableStock(0, stock, "L", "Red"))
        assertEquals(8, VariantStockPolicy.availableStock(0, stock, "L", "Blue"))
        assertEquals(0, VariantStockPolicy.availableStock(0, stock, "XL", "Green"))
    }
}
