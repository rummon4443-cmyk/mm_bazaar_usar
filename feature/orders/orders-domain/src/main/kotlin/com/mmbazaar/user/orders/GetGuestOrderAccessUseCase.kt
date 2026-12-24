package com.mmbazaar.user.orders

class GetGuestOrderAccessUseCase(private val repository: GuestOrderAccessRepository) {
    suspend operator fun invoke(): GuestOrderAccess = repository.get()
}
