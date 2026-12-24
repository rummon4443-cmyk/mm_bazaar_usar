package com.mmbazaar.user.catalog.ui

import com.mmbazaar.user.catalog.CatalogProduct

/** App host callbacks for catalog navigation and cart/wishlist actions. */
interface CatalogActionsOwner {
    fun onCatalogProductSelected(product: CatalogProduct)
    fun onCatalogQuickAdd(product: CatalogProduct)
    fun onCatalogBuyNow(product: CatalogProduct)
    fun onCatalogWishlistToggle(product: CatalogProduct)
    fun isCatalogWishlistEnabled(): Boolean
    fun isCatalogBrandVisible(): Boolean
    fun isCatalogOldPriceVisible(): Boolean
    fun isCatalogWishlistVisible(): Boolean
    fun isCatalogProductWishlisted(productId: String): Boolean
}
