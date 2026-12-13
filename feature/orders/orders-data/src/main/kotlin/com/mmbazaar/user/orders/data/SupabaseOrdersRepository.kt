package com.mmbazaar.user.orders.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.orders.OrderDetails
import com.mmbazaar.user.orders.OrderItem
import com.mmbazaar.user.orders.OrderSummary
import com.mmbazaar.user.orders.OrderTrackingEvent
import com.mmbazaar.user.orders.PhoneTrackedOrder
import com.mmbazaar.user.orders.TrackedOrderItem
import com.mmbazaar.user.orders.OrdersRepository
import org.json.JSONObject
import org.json.JSONArray

/** Reads only the authenticated, row-level-security-safe order RPC used by the legacy customer app. */
class SupabaseOrdersRepository(private val supabase: Supabase) : OrdersRepository {
    override suspend fun getOrders(): List<OrderSummary> {
        if (supabase.userId.isNullOrBlank()) return emptyList()
        val rows = supabase.selectAll("rpc/get_my_orders_safe", "select=*")
        return (0 until rows.length()).mapNotNull { index ->
            rows.optJSONObject(index)?.toOrderSummary()
        }
    }

    override suspend fun getGuestOrders(orderId: String, accessToken: String): List<OrderSummary> {
        val rows = JSONArray(
            supabase.rpc(
                "get_guest_orders_with_token",
                JSONObject().put("p_order_id", orderId).put("p_access_token", accessToken)
            )
        )
        return (0 until rows.length()).mapNotNull { index ->
            rows.optJSONObject(index)?.toOrderSummary()
        }
    }

    override suspend fun cancelOrder(orderId: String, guestAccessToken: String?) {
        supabase.rpc(
            "cancel_guest_order_with_token",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_access_token", guestAccessToken ?: JSONObject.NULL)
        )
    }

    private fun JSONObject.toOrderSummary(): OrderSummary {
        val orderId = optString("id")
        if (orderId.isBlank()) return OrderSummary("", "", "", 0.0, "", 0)
        val itemsJson = optJSONArray("items") ?: JSONArray()
        val items = (0 until itemsJson.length()).mapNotNull { index ->
            itemsJson.optJSONObject(index)?.let { item ->
                OrderItem(item.optString("title", "পণ্য"), item.optInt("qty", 1))
            }
        }
        val courier = optJSONObject("courier_info")
        return OrderSummary(
            id = orderId,
            orderNumber = optString("order_code").ifBlank { orderId.take(8) },
            status = optString("status", "unknown"),
            total = optDouble("total_amount"),
            createdAt = optString("created_at"),
            itemCount = itemsJson.length(),
            items = items,
            courierService = courier?.optString("service")?.takeIf(String::isNotBlank),
            trackingId = courier?.optString("trackingId")?.takeIf(String::isNotBlank)
        )
    }

    override suspend fun trackByPhoneAndCode(phone: String, orderCode: String): PhoneTrackedOrder? {
        val rows = JSONArray(
            supabase.rpc(
                "track_order_by_phone_and_code",
                JSONObject().put("p_phone", phone).put("p_order_code", orderCode)
            )
        )
        val row = rows.optJSONObject(0) ?: return null
        val items = row.optJSONArray("items") ?: JSONArray()
        val courier = row.optJSONObject("courier_info")
        return PhoneTrackedOrder(
            id = row.optString("id"),
            status = row.optString("status"),
            createdAt = row.optString("created_at"),
            totalAmount = row.optDouble("total_amount"),
            items = (0 until items.length()).mapNotNull { index ->
                items.optJSONObject(index)?.let { item ->
                    TrackedOrderItem(item.optString("title", "পণ্য"), item.optInt("qty", 1))
                }
            },
            courierService = courier?.optString("service")?.takeIf(String::isNotBlank),
            trackingId = courier?.optString("trackingId")?.takeIf(String::isNotBlank)
        )
    }

    override suspend fun getOrder(orderId: String): OrderDetails? {
        if (supabase.userId.isNullOrBlank()) return null
        val rows = supabase.selectAll("rpc/get_my_orders_safe", "select=*")
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            if (row.optString("id") != orderId) continue
            val summary = OrderSummary(
                id = orderId,
                orderNumber = row.optString("order_code").ifBlank { orderId.take(8) },
                status = row.optString("status", "unknown"),
                total = row.optDouble("total_amount"),
                createdAt = row.optString("created_at"),
                itemCount = row.optJSONArray("items")?.length() ?: 0
            )
            val courier = row.optJSONObject("courier_info") ?: JSONObject()
            val trackingId = courier.optString("trackingId")
            val events = if (summary.status.isBlank()) emptyList() else listOf(
                OrderTrackingEvent(summary.status, courier.optString("service").takeIf(String::isNotBlank), row.optString("updated_at").takeIf(String::isNotBlank))
            )
            return OrderDetails(
                summary = summary,
                deliveryAddress = row.optString("address").takeIf(String::isNotBlank),
                paymentMethod = row.optString("payment_method").takeIf(String::isNotBlank),
                customerNote = row.optString("notes").takeIf(String::isNotBlank),
                trackingEvents = events + if (trackingId.isNotBlank()) listOf(OrderTrackingEvent("tracking", trackingId, null)) else emptyList()
            )
        }
        return null
    }
}
