package com.mmbazaar.user.productdetails.ui

import com.mmbazaar.user.productdetails.ProductDetails

/** Host callbacks for navigation and cart actions; the Product Details feature owns its UI. */
interface ProductDetailsActionsOwner {
    fun isProductOptionEnabled(option: String): Boolean
    fun addProductToCart(product: ProductDetails, size: String, color: String)
    fun buyProductNow(product: ProductDetails, size: String, color: String)
    fun shareProduct(product: ProductDetails)
    fun showProductReviews(product: ProductDetails)
    fun writeProductReview(product: ProductDetails)
    fun zoomProductImage(url: String, gallery: List<String>)
}
