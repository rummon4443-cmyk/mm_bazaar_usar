package com.mmbazaar.user.orders.ui

import androidx.lifecycle.ViewModelProvider

/** App composition-root contract for creating the Orders ViewModel. */
interface OrdersViewModelFactoryOwner {
    fun ordersViewModelFactory(): ViewModelProvider.Factory
}
