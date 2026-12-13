package com.mmbazaar.user.catalog

import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogFilterPolicyTest {
    private val products = listOf(
        CatalogProduct("p1", "Smart Watch", "Tech", "Bluetooth watch", "c1", "Electronics", 1200.0, "2026-02-01", 4),
        CatalogProduct("p2", "Leather Bag", "Style", "Daily backpack", "c2", "Fashion", 800.0, "2026-03-01", 0),
        CatalogProduct("p3", "Analog Clock", "Home", "Wall clock", "c1", "Electronics", 500.0, "2026-01-01", 2)
    )

    @Test fun bengaliSearchExpandsToEnglishSynonyms() {
        assertEquals(listOf("p1", "p3"), CatalogFilterPolicy.filterProducts(
            products, "ঘড়ি", "all", 0.0, Double.MAX_VALUE, false, "newest"
        ).map { it.id })
    }

    @Test fun categoryPriceAndStockFiltersCompose() {
        assertEquals(listOf("p1"), CatalogFilterPolicy.filterProducts(
            products, "", "c1", 1000.0, 1500.0, true, "newest"
        ).map { it.id })
    }

    @Test fun rankedSearchKeepsServerRelevanceUnlessPriceSortRequested() {
        assertEquals(listOf("p3", "p1"), CatalogFilterPolicy.filterProducts(
            products, "clock", "all", 0.0, Double.MAX_VALUE, false, "newest", listOf("p3", "p1")
        ).map { it.id })
        assertEquals(listOf("p3", "p1"), CatalogFilterPolicy.filterProducts(
            products, "clock", "all", 0.0, Double.MAX_VALUE, false, "price_asc", listOf("p3", "p1")
        ).map { it.id })
        assertEquals(listOf("p1", "p3"), CatalogFilterPolicy.filterProducts(
            products, "clock", "all", 0.0, Double.MAX_VALUE, false, "price_desc", listOf("p3", "p1")
        ).map { it.id })
    }
}
