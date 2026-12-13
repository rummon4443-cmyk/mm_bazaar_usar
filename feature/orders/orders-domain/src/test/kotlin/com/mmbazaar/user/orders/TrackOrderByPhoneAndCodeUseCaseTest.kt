package com.mmbazaar.user.orders

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackOrderByPhoneAndCodeUseCaseTest {
    private class FakeRepository : OrdersRepository {
        var phone: String? = null
        var code: String? = null
        override suspend fun getOrders() = emptyList<OrderSummary>()
        override suspend fun getGuestOrders(orderId: String, accessToken: String) = emptyList<OrderSummary>()
        override suspend fun getOrder(orderId: String): OrderDetails? = null
        override suspend fun cancelOrder(orderId: String, guestAccessToken: String?) {}
        override suspend fun trackByPhoneAndCode(phone: String, orderCode: String): PhoneTrackedOrder? {
            this.phone = phone
            this.code = orderCode
            return null
        }
    }

    @Test fun normalizesPhoneAndOrderCodeBeforeRepositoryCall() = runBlocking {
        val repository = FakeRepository()
        val result = TrackOrderByPhoneAndCodeUseCase(repository)("017 1234-5678", "ABCD-1234-EFGH")
        assertNull(result)
        assertEquals("01712345678", repository.phone)
        assertEquals("abcd1234efgh", repository.code)
    }

    @Test fun rejectsInvalidPhoneAndShortCode() = runBlocking {
        val repository = FakeRepository()
        val badPhone = runCatching {
            TrackOrderByPhoneAndCodeUseCase(repository)("01234567890", "abcd1234efgh")
        }.exceptionOrNull()
        assertTrue(badPhone is IllegalArgumentException)
        val shortCode = runCatching {
            TrackOrderByPhoneAndCodeUseCase(repository)("01712345678", "short")
        }.exceptionOrNull()
        assertTrue(shortCode is IllegalArgumentException)
        assertNull(repository.phone)
    }
}
