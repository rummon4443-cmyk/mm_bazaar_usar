package com.mmbazaar.user.productdetails.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.productdetails.GetProductDetailsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductDetailsViewModel(
    private val getProductDetails: GetProductDetailsUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(ProductDetailsUiState())
    val state: StateFlow<ProductDetailsUiState> = _state.asStateFlow()

    fun load(productId: String) {
        viewModelScope.launch {
            _state.value = ProductDetailsUiState(isLoading = true)
            runCatching { getProductDetails(productId) }
                .onSuccess { product ->
                    _state.value = ProductDetailsUiState(
                        product = product,
                        errorMessage = if (product == null) "পণ্যটি পাওয়া যায়নি" else null
                    )
                }
                .onFailure {
                    _state.value = ProductDetailsUiState(
                        errorMessage = it.message ?: "পণ্যের তথ্য লোড করা যায়নি"
                    )
                }
        }
    }
}
