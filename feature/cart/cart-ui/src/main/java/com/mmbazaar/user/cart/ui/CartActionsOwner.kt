package com.mmbazaar.user.cart.ui
import com.mmbazaar.user.cart.CartItem
interface CartActionsOwner {
 fun onCartCheckoutRequested(items:List<CartItem>)
}
