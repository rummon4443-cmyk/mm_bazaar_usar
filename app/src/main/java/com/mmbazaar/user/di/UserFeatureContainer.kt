package com.mmbazaar.user.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mmbazaar.user.account.*
import com.mmbazaar.user.account.data.SupabaseAccountRepository
import com.mmbazaar.user.account.ui.AccountViewModel
import com.mmbazaar.user.auth.RequestPasswordResetUseCase
import com.mmbazaar.user.auth.SignInUseCase
import com.mmbazaar.user.auth.SignOutUseCase
import com.mmbazaar.user.auth.SignUpUseCase
import com.mmbazaar.user.auth.data.SupabaseAuthRepository
import com.mmbazaar.user.auth.ui.AuthViewModel
import com.mmbazaar.user.cart.AddCartItemUseCase
import com.mmbazaar.user.cart.CartItem
import com.mmbazaar.user.cart.ReplaceCartItemsUseCase
import com.mmbazaar.user.cart.GetCartItemsUseCase
import com.mmbazaar.user.cart.RemoveCartItemUseCase
import com.mmbazaar.user.cart.UpdateCartQuantityUseCase
import com.mmbazaar.user.cart.data.LocalCartRepository
import com.mmbazaar.user.cart.ui.CartViewModel
import com.mmbazaar.user.catalog.GetCatalogProductsUseCase
import com.mmbazaar.user.catalog.GetRankedProductIdsUseCase
import com.mmbazaar.user.catalog.CatalogQuery
import com.mmbazaar.user.catalog.data.SupabaseCatalogRepository
import com.mmbazaar.user.catalog.ui.CatalogViewModel
import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.core.network.StoreRealtime
import com.mmbazaar.user.home.GetHomeContentUseCase
import com.mmbazaar.user.home.GetHomeProductPageUseCase
import com.mmbazaar.user.home.GetStoreSettingsUseCase
import com.mmbazaar.user.home.HomeContent
import com.mmbazaar.user.home.data.SupabaseHomeRepository
import com.mmbazaar.user.home.ui.HomeViewModel
import com.mmbazaar.user.reviews.*
import com.mmbazaar.user.reviews.data.SupabaseReviewsRepository
import com.mmbazaar.user.reviews.ui.ReviewsViewModel
import com.mmbazaar.user.notifications.*
import com.mmbazaar.user.notifications.data.SupabaseNotificationsRepository
import com.mmbazaar.user.notifications.ui.NotificationsViewModel
import com.mmbazaar.user.support.*
import com.mmbazaar.user.support.data.SupabaseSupportRepository
import com.mmbazaar.user.support.ui.SupportViewModel
import com.mmbazaar.user.checkout.GetCheckoutQuoteUseCase
import com.mmbazaar.user.checkout.SubmitCheckoutUseCase
import com.mmbazaar.user.checkout.data.SupabaseCheckoutRepository
import com.mmbazaar.user.checkout.ui.CheckoutViewModel
import com.mmbazaar.user.orders.GetOrderDetailsUseCase
import com.mmbazaar.user.orders.CancelOrderUseCase
import com.mmbazaar.user.orders.TrackOrderByPhoneAndCodeUseCase
import com.mmbazaar.user.orders.GetOrdersUseCase
import com.mmbazaar.user.orders.GetGuestOrdersUseCase
import com.mmbazaar.user.orders.GetGuestOrderAccessUseCase
import com.mmbazaar.user.orders.SaveGuestOrderAccessUseCase
import com.mmbazaar.user.orders.GuestOrderAccess
import com.mmbazaar.user.orders.data.LocalGuestOrderAccessRepository
import com.mmbazaar.user.orders.data.SupabaseOrdersRepository
import com.mmbazaar.user.orders.ui.OrdersViewModel
import com.mmbazaar.user.productdetails.GetProductDetailsUseCase
import com.mmbazaar.user.productdetails.data.SupabaseProductDetailsRepository
import com.mmbazaar.user.productdetails.ui.ProductDetailsViewModel
import com.mmbazaar.user.wishlist.GetWishlistUseCase
import com.mmbazaar.user.wishlist.ToggleWishlistUseCase
import com.mmbazaar.user.wishlist.ReplaceWishlistProductIdsUseCase
import com.mmbazaar.user.wishlist.data.LocalWishlistRepository
import com.mmbazaar.user.wishlist.ui.WishlistViewModel

/**
 * App-level composition root for feature dependencies.
 * Feature modules expose contracts and constructors; only app wires implementations.
 */
class UserFeatureContainer(context: Context) {
    private val appContext = context.applicationContext

    private val supabase = Supabase(appContext)
    val currentUserId: String? get() = supabase.userId
    val currentEmail: String? get() = supabase.email
    suspend fun signOut() = SignOutUseCase(authRepository)()
    suspend fun getCartItems() = GetCartItemsUseCase(cartRepository)()
    suspend fun saveCartItems(items: List<com.mmbazaar.user.cart.CartItem>) = ReplaceCartItemsUseCase(cartRepository)(items)
    suspend fun addCartItem(item: CartItem) = AddCartItemUseCase(cartRepository)(item)
    suspend fun clearCartItems() = ReplaceCartItemsUseCase(cartRepository)(emptyList())
    suspend fun getWishlistProductIds() = GetWishlistUseCase(wishlistRepository)()
    suspend fun saveWishlistProductIds(ids: Set<String>) = ReplaceWishlistProductIdsUseCase(wishlistRepository)(ids)
    suspend fun toggleWishlistProductId(productId: String) = ToggleWishlistUseCase(wishlistRepository)(productId)

    fun createStoreRealtime(onChange: (String) -> Unit): StoreRealtime = StoreRealtime(supabase, onChange)

    private val authRepository = SupabaseAuthRepository(supabase)
    private val catalogRepository = SupabaseCatalogRepository(supabase)
    private val productDetailsRepository = SupabaseProductDetailsRepository(supabase)
    private val cartRepository = LocalCartRepository(appContext)
    private val wishlistRepository = LocalWishlistRepository(appContext)
    private val ordersRepository = SupabaseOrdersRepository(supabase)
    private val guestOrderAccessRepository = LocalGuestOrderAccessRepository(appContext)
    private val checkoutRepository = SupabaseCheckoutRepository(supabase)
    private val homeRepository = SupabaseHomeRepository(supabase)
    private val accountRepository = SupabaseAccountRepository(supabase)
    private val reviewsRepository = SupabaseReviewsRepository(supabase)
    private val notificationsRepository = SupabaseNotificationsRepository(supabase)
    private val supportRepository = SupabaseSupportRepository(supabase)

    fun createAuthViewModel() = AuthViewModel(
        SignInUseCase(authRepository), SignUpUseCase(authRepository),
        RequestPasswordResetUseCase(authRepository), SignOutUseCase(authRepository)
    )

    suspend fun getRankedCatalogProductIds(query: CatalogQuery) =
        GetRankedProductIdsUseCase(catalogRepository)(query)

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

    suspend fun trackOrderByPhoneAndCode(phone: String, orderCode: String) =
        TrackOrderByPhoneAndCodeUseCase(ordersRepository)(phone, orderCode)

    suspend fun getGuestOrderAccess() = GetGuestOrderAccessUseCase(guestOrderAccessRepository)()

    suspend fun saveGuestOrderAccess(orderIds: List<String>, tokens: Map<String, String>) =
        SaveGuestOrderAccessUseCase(guestOrderAccessRepository)(GuestOrderAccess(orderIds, tokens))

    suspend fun getGuestOrders(orderId: String, accessToken: String) =
        GetGuestOrdersUseCase(ordersRepository)(orderId, accessToken)

    suspend fun cancelOrder(orderId: String, accessToken: String? = null) =
        CancelOrderUseCase(ordersRepository)(orderId, accessToken)

    fun createOrdersViewModel() = OrdersViewModel(
        GetOrdersUseCase(ordersRepository), GetOrderDetailsUseCase(ordersRepository),
        CancelOrderUseCase(ordersRepository), GetGuestOrdersUseCase(ordersRepository),
        TrackOrderByPhoneAndCodeUseCase(ordersRepository)
    )

    suspend fun loadHomeContent(): HomeContent = GetHomeContentUseCase(homeRepository)()

    suspend fun loadStoreSettings() = GetStoreSettingsUseCase(homeRepository)()

    suspend fun loadHomeProductPage(offset: Int, limit: Int) = GetHomeProductPageUseCase(homeRepository)(offset, limit)

    fun createHomeViewModel() = HomeViewModel(GetHomeContentUseCase(homeRepository))

    suspend fun getCustomerProfile() = GetCustomerProfileUseCase(accountRepository)()

    suspend fun getProductDetails(productId: String) = GetProductDetailsUseCase(productDetailsRepository)(productId)


    fun createAccountViewModel() = AccountViewModel(
        GetCustomerProfileUseCase(accountRepository), SaveCustomerProfileUseCase(accountRepository),
        GetSavedAddressesUseCase(accountRepository)
    )

    suspend fun submitReview(productId: String, rating: Int, text: String) =
        SubmitProductReviewUseCase(reviewsRepository)(productId, rating, text)

    fun createReviewsViewModel() = ReviewsViewModel(
        GetProductReviewsUseCase(reviewsRepository), SubmitProductReviewUseCase(reviewsRepository)
    )

    fun createNotificationsViewModel() = NotificationsViewModel(
        GetNotificationsUseCase(notificationsRepository), MarkNotificationReadUseCase(notificationsRepository)
    )

    suspend fun getLatestIncomingSupportMessage() =
        GetLatestIncomingSupportMessageUseCase(supportRepository)()

    suspend fun hasUnreadSupportMessages(): Boolean =
        HasUnreadSupportMessagesUseCase(supportRepository)()

    fun createSupportViewModel() = SupportViewModel(
        GetSupportMessagesUseCase(supportRepository),
        SendSupportMessageUseCase(supportRepository),
        GetCurrentSupportUserIdUseCase(supportRepository),
        MarkSupportMessagesReadUseCase(supportRepository),
        GetSupportStatusUseCase(supportRepository),
        SendSupportAttachmentUseCase(supportRepository),
        GetSupportAttachmentUrlUseCase(supportRepository),
        ToggleSupportReactionUseCase(supportRepository),
        ToggleSupportStarUseCase(supportRepository),
        EditSupportMessageUseCase(supportRepository),
        DeleteSupportMessageUseCase(supportRepository),
        ForwardSupportMessageUseCase(supportRepository),
        SetSupportPresenceUseCase(supportRepository)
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
    fun homeViewModelFactory() = factory { createHomeViewModel() }
    fun accountViewModelFactory() = factory { createAccountViewModel() }
    fun reviewsViewModelFactory() = factory { createReviewsViewModel() }
    fun notificationsViewModelFactory() = factory { createNotificationsViewModel() }
    fun supportViewModelFactory() = factory { createSupportViewModel() }

    private fun <T : ViewModel> factory(creator: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
                return creator() as VM
            }
        }
}
