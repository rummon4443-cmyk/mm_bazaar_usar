package com.mmbazaar.user.core.model

/** Shared, platform-independent stock calculation for product variants. */
object VariantStockPolicy {
    fun availableStock(
        baseStock: Int,
        variantStock: Map<String, Int>,
        size: String = "",
        color: String = ""
    ): Int {
        if (variantStock.isEmpty()) return baseStock.coerceAtLeast(0)
        if (size.isBlank() && color.isBlank()) {
            return variantStock.values.sumOf { it.coerceAtLeast(0) }
        }
        listOf("$size|$color", "$size|", "|$color", "|").forEach { key ->
            if (variantStock.containsKey(key)) return variantStock.getValue(key).coerceAtLeast(0)
        }
        return 0
    }
}
