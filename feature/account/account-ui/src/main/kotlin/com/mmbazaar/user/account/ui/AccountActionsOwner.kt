package com.mmbazaar.user.account.ui

/** Navigation and platform actions delegated to the app composition root. */
interface AccountActionsOwner {
    fun openAccountAuth()
    fun openAccountOrders()
    fun openAccountTracking()
    fun openAccountNotifications()
    fun openAccountChat()
    fun openAccountPolicy(key: String, title: String)
    fun openAccountHelpline()
    fun openAccountExternal(url: String)
    fun accountSignOut()
}
