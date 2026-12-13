package com.mmbazaar.user.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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

    private val catalogRepository = SupabaseCatalogRepository(supabase)
    private val productDetailsRepository = SupabaseProductDetailsRepository(supabase)
    private val cartRepository = LocalCartRepository(appContext)
    private val wishlistRepository = LocalWishlistRepository(appContext)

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

    fun createWishlistViewModel() = WishlistViewModel(
        GetWishlistUseCase(wishlistRepository),
        ToggleWishlistUseCase(wishlistRepository)
    )

    fun catalogViewModelFactory() = factory { createCatalogViewModel() }
    fun productDetailsViewModelFactory() = factory { createProductDetailsViewModel() }
    fun cartViewModelFactory() = factory { createCartViewModel() }
    fun wishlistViewModelFactory() = factory { createWishlistViewModel() }

    private fun <T : ViewModel> factory(creator: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
                return creator() as VM
            }
        }
}
