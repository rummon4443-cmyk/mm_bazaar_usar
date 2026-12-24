package com.mmbazaar.user.cart.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.cart.AddCartItemUseCase
import com.mmbazaar.user.cart.CartItem
import com.mmbazaar.user.cart.GetCartItemsUseCase
import com.mmbazaar.user.cart.RemoveCartItemUseCase
import com.mmbazaar.user.cart.UpdateCartQuantityUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CartViewModel(
    private val getItems: GetCartItemsUseCase,
    private val addItem: AddCartItemUseCase,
    private val updateQuantity: UpdateCartQuantityUseCase,
    private val removeItem: RemoveCartItemUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState(isLoading = true))
    val state: StateFlow<CartUiState> = _state.asStateFlow()

    fun refresh() = launchState { getItems() }
    fun add(item: CartItem) = launchState { addItem(item) }
    fun update(key: String, quantity: Int) = launchState { updateQuantity(key, quantity) }
    fun remove(key: String) = launchState { removeItem(key) }

    private fun launchState(block: suspend () -> List<CartItem>) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _state.value = CartUiState(items = it) }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = it.message ?: "কার্ট আপডেট করা যায়নি"
                    )
                }
        }
    }
}
