package com.mmbazaar.user.wishlist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.wishlist.GetWishlistUseCase
import com.mmbazaar.user.wishlist.ToggleWishlistUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WishlistViewModel(
    private val getWishlist: GetWishlistUseCase,
    private val toggleWishlist: ToggleWishlistUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(WishlistUiState(isLoading = true))
    val state: StateFlow<WishlistUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            runCatching { getWishlist() }
                .onSuccess { _state.value = WishlistUiState(productIds = it) }
                .onFailure {
                    _state.value = WishlistUiState(errorMessage = it.message ?: "Wishlist লোড করা যায়নি")
                }
        }
    }

    fun toggle(productId: String) {
        viewModelScope.launch {
            runCatching { toggleWishlist(productId) }
                .onSuccess { _state.value = WishlistUiState(productIds = it) }
                .onFailure {
                    _state.value = _state.value.copy(errorMessage = it.message ?: "Wishlist আপডেট করা যায়নি")
                }
        }
    }
}
