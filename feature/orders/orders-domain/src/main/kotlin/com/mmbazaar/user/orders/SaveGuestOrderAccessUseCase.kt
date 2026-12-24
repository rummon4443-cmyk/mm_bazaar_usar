package com.mmbazaar.user.orders

class SaveGuestOrderAccessUseCase(private val repository: GuestOrderAccessRepository) {
    suspend operator fun invoke(access: GuestOrderAccess) {
        require(access.orderIds.none(String::isBlank)) { "Guest order IDs must not be blank" }
        require(access.accessTokens.all { (id, token) -> id.isNotBlank() && token.isNotBlank() }) {
            "Guest order access tokens must not be blank"
        }
        repository.save(access)
    }
}
