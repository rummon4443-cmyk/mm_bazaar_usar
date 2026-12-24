package com.mmbazaar.user.wishlist.ui
data class WishlistProductDisplay(val id:String,val title:String,val price:Double)
interface WishlistActionsOwner {
 fun wishlistProductInfo(productId:String):WishlistProductDisplay?
 fun onWishlistProductSelected(productId:String)
 fun onWishlistItemRemoved(productId:String)
}
