package com.mmbazaar.user.orders

data class GuestOrderAccess(
    val orderIds: List<String> = emptyList(),
    val accessTokens: Map<String, String> = emptyMap()
)

interface GuestOrderAccessRepository {
    suspend fun get(): GuestOrderAccess
    suspend fun save(access: GuestOrderAccess)
}
