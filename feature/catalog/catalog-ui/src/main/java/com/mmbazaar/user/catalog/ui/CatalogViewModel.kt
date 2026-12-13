package com.mmbazaar.user.catalog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.catalog.CatalogQuery
import com.mmbazaar.user.catalog.GetCatalogProductsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CatalogViewModel(
    private val getCatalogProducts: GetCatalogProductsUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    private var query = CatalogQuery()

    fun load() = search(query)

    fun search(value: CatalogQuery) {
        query = value
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { getCatalogProducts(value) }
                .onSuccess { _state.value = CatalogUiState(products = it) }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = it.message ?: "পণ্য লোড করা যায়নি"
                    )
                }
        }
    }
}
