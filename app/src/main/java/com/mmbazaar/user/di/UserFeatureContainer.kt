package com.mmbazaar.user.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mmbazaar.user.auth.RequestPasswordResetUseCase
import com.mmbazaar.user.auth.SignInUseCase
import com.mmbazaar.user.auth.SignOutUseCase
import com.mmbazaar.user.auth.SignUpUseCase
import com.mmbazaar.user.auth.data.SupabaseAuthRepository
import com.mmbazaar.user.auth.ui.AuthViewModel
import com.mmbazaar.user.cart.AddCartItemUseCase
import com.mmbazaar.user.cart.GetCartItemsUseCase
import com.mmbazaar.user.cart.RemoveCartItemUseCase
import com.mmbazaar.user.cart.UpdateCartQuantityUseCase
import com.mmbazaar.user.cart.data.LocalCartRepository
import com.mmbazaar.user.cart.ui.CartViewModel
import com.mmbazaar.user.catalog.GetCatalogProductsUseCase
import com.mmbazaar.user.catalog.data.SupabaseCatalogRepository
import com.mmbazaar.user.catalog.ui.CatalogViewModel
import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.checkout.GetCheckoutQuoteUseCase
import com.mmbazaar.user.checkout.SubmitCheckoutUseCase
import com.mmbazaar.user.checkout.data.SupabaseCheckoutRepository
import com.mmbazaar.user.checkout.ui.CheckoutViewModel
import com.mmbazaar.user.orders.GetOrderDetailsUseCase
import com.mmbazaar.user.orders.GetOrdersUseCase
import com.mmbazaar.user.orders.data.SupabaseOrdersRepository
import com.mmbazaar.user.orders.ui.OrdersViewModel
import com.mmbazaar.user.productdetails.GetProductDetailsUseCase
import com.mmbazaar.user.productdetails.data.SupabaseProductDetailsRepository
import com.mmbazaar.user.productdetails.ui.ProductDetailsViewModel
import com.mmbazaar.user.wishlist.GetWishlistUseCase
import com.mmbazaar.user.wishlist.ToggleWishlistUseCase
import com.mmbazaar.user.wishlist.data.LocalWishlistRepository
import com.mmbazaar.user.wishlist.ui.WishlistViewModel

/**
 * App-level composition root for feature dependencies.
 * Feature modules expose contracts and constructors; only app wires implementations.
 */
class UserFeatureContainer(context: Context) {
    private val appContext = context.applicationContext

    val supabase = Supabase(appContext)

    private val authRepository = SupabaseAuthRepository(supabase)
    private val catalogRepository = SupabaseCatalogRepository(supabase)
    private val productDetailsRepository = SupabaseProductDetailsRepository(supabase)
    private val cartRepository = LocalCartRepository(appContext)
    private val wishlistRepository = LocalWishlistRepository(appContext)
    private val ordersRepository = SupabaseOrdersRepository(supabase)
    private val checkoutRepository = SupabaseCheckoutRepository(supabase)

    fun createAuthViewModel() = AuthViewModel(
        SignInUseCase(authRepository), SignUpUseCase(authRepository),
        RequestPasswordResetUseCase(authRepository), SignOutUseCase(authRepository)
    )

    fun createCatalogViewModel() = CatalogViewModel(
        GetCatalogProductsUseCase(catalogRepository)
    )

    fun createProductDetailsViewModel() = ProductDetailsViewModel(
        GetProductDetailsUseCase(productDetailsRepository)
    )

    fun createCartViewModel() = CartViewModel(
        GetCartItemsUseCase(cartRepository),
        AddCartItemUseCase(cartRepository),
        UpdateCartQuantityUseCase(cartRepository),
        RemoveCartItemUseCase(cartRepository)
    )

    fun createCheckoutViewModel() = CheckoutViewModel(
        GetCheckoutQuoteUseCase(checkoutRepository), SubmitCheckoutUseCase(checkoutRepository)
    )

    fun createOrdersViewModel() = OrdersViewModel(
        GetOrdersUseCase(ordersRepository), GetOrderDetailsUseCase(ordersRepository)
    )

    fun createWishlistViewModel() = WishlistViewModel(
        GetWishlistUseCase(wishlistRepository),
        ToggleWishlistUseCase(wishlistRepository)
    )

    fun authViewModelFactory() = factory { createAuthViewModel() }
    fun catalogViewModelFactory() = factory { createCatalogViewModel() }
    fun productDetailsViewModelFactory() = factory { createProductDetailsViewModel() }
    fun cartViewModelFactory() = factory { createCartViewModel() }
    fun wishlistViewModelFactory() = factory { createWishlistViewModel() }
    fun ordersViewModelFactory() = factory { createOrdersViewModel() }
    fun checkoutViewModelFactory() = factory { createCheckoutViewModel() }

    private fun <T : ViewModel> factory(creator: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
                return creator() as VM
            }
        }
}
