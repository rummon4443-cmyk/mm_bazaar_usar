package com.mmbazaar.user.checkout.data

import com.mmbazaar.user.checkout.CheckoutLine
import com.mmbazaar.user.checkout.CheckoutQuote
import com.mmbazaar.user.checkout.CheckoutRepository
import com.mmbazaar.user.checkout.CheckoutRequest
import com.mmbazaar.user.checkout.CheckoutSubmission
import com.mmbazaar.user.checkout.CheckoutPricingConfig
import com.mmbazaar.user.checkout.CheckoutPricingPolicy
import com.mmbazaar.user.checkout.DeliveryAddress
import com.mmbazaar.user.core.network.Supabase
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Supabase adapter for the legacy checkout contract.
 *
 * The server RPC remains responsible for stock checks, order persistence and
 * guest-token creation. This adapter deliberately keeps the existing RPC name
 * and parameter names unchanged.
 */
class SupabaseCheckoutRepository(
    private val supabase: Supabase
) : CheckoutRepository {

    override suspend fun quote(
        lines: List<CheckoutLine>,
        address: DeliveryAddress,
        couponCode: String
    ): CheckoutQuote {
        val subtotal = lines.sumOf { it.lineTotal }
        require(subtotal.isFinite() && subtotal >= 0.0) { "পণ্যের মোট মূল্য সঠিক নয়" }
        val config = loadStoreSettings()
        val discount = if (couponCode.isBlank()) 0.0 else calculateCouponDiscount(couponCode, subtotal)
        return CheckoutPricingPolicy.quote(
            lines = lines,
            deliveryZone = address.deliveryZone,
            discount = discount,
            config = CheckoutPricingConfig(
                deliveryInside = config.optDouble("del_in", 60.0),
                deliveryOutside = config.optDouble("del_out", 120.0),
                freeDeliveryThreshold = config.optDouble("free_delivery_threshold", 0.0),
                taxPercent = config.optDouble("tax", 0.0)
            )
        )
    }

    override suspend fun submit(request: CheckoutRequest): CheckoutSubmission {
        val config = loadStoreSettings()
        val toggles = loadFeatureToggles()
        check(!config.optBoolean("maintenance", false)) { "দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে" }
        if (supabase.userId == null) {
            check(toggles.optBoolean("f_s_guest_checkout", true)) { "অর্ডার করতে আগে লগইন করুন" }
        } else {
            val userRows = supabase.select("users", "select=is_blocked&id=eq.${supabase.userId}")
            check(userRows.length() == 0 || !userRows.getJSONObject(0).optBoolean("is_blocked", false)) {
                "আপনার অ্যাকাউন্ট ব্লক করা হয়েছে"
            }
        }
        when (request.paymentCode) {
            "cod" -> check(config.optBoolean("cod_on", true)) { "ক্যাশ অন ডেলিভারি বন্ধ আছে" }
            "bkash" -> check(config.optBoolean("bkash_on", true) && config.optString("bkash").isNotBlank()) {
                "বিকাশ পেমেন্ট বর্তমানে চালু নেই"
            }
            "nagad" -> check(config.optBoolean("nagad_on", true) && config.optString("nagad").isNotBlank()) {
                "নগদ পেমেন্ট বর্তমানে চালু নেই"
            }
        }

        if (request.paymentCode != "cod" && toggles.optBoolean("f_s_trx_required", true)) {
            check(request.transactionId.isNotBlank()) { "TrxID দিন" }
        }
        val quote = quote(request.lines, request.address, request.couponCode)
        val minimumOrder = config.optDouble("min_order", 0.0)
        check(quote.payableTotal >= minimumOrder) {
            "ন্যূনতম অর্ডার ৳${minimumOrder.toLong()}"
        }

        val items = JSONArray().apply {
            request.lines.forEach { line ->
                put(
                    JSONObject()
                        .put("id", line.productId)
                        .put("qty", line.quantity)
                        .put("selectedSize", line.size)
                        .put("selectedColor", line.color)
                )
            }
        }
        val payload = JSONObject()
            .put("p_customer_name", request.address.recipientName)
            .put("p_phone", request.address.phone.filter(Char::isDigit))
            .put("p_address", request.address.addressLine)
            .put("p_notes", request.customerNote.orEmpty())
            .put("p_delivery_zone", request.address.deliveryZone)
            .put("p_delivery_charge", quote.deliveryFee)
            .put("p_tax", quote.tax)
            .put("p_payment_method", request.paymentCode)
            .put("p_trx_id", request.transactionId)
            .put("p_coupon_code", request.couponCode.trim().uppercase(Locale.ROOT))
            .put("p_items", items)

        val response = JSONObject(supabase.rpc("place_order_with_guest_token", payload))
        val orderId = response.optString("order_id")
        check(orderId.isNotBlank()) { "অর্ডার নম্বর পাওয়া যায়নি" }
        val guestToken = if (supabase.userId == null) {
            response.optString("access_token").takeIf(String::isNotBlank)
        } else null
        return CheckoutSubmission(orderId, guestToken)
    }

    private suspend fun loadStoreSettings(): JSONObject {
        val rows = supabase.select("settings", "select=id,data")
        val defaults = JSONObject()
            .put("del_in", 60)
            .put("del_out", 120)
            .put("tax", 0)
            .put("min_order", 0)
            .put("free_delivery_threshold", 0)
            .put("cod_on", true)
            .put("bkash_on", true)
            .put("nagad_on", true)
            .put("maintenance", false)
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            if (row.optString("id") == "global_config") {
                val remote = row.optJSONObject("data") ?: continue
                val keys = remote.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    defaults.put(key, remote.get(key))
                }
                break
            }
        }
        return defaults
    }

    private suspend fun loadFeatureToggles(): JSONObject {
        val rows = supabase.select("settings", "select=id,data")
        val defaults = JSONObject().put("f_s_guest_checkout", true).put("f_s_trx_required", true)
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            if (row.optString("id") == "feature_toggles") {
                val remote = row.optJSONObject("data") ?: continue
                val keys = remote.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    defaults.put(key, remote.get(key))
                }
                break
            }
        }
        return defaults
    }

    private suspend fun calculateCouponDiscount(code: String, subtotal: Double): Double {
        val normalized = code.trim().uppercase(Locale.ROOT)
        require(normalized.isNotBlank()) { "কুপন কোড লিখুন" }
        val encodedCode = java.net.URLEncoder.encode(normalized, "UTF-8")
        val rows = supabase.select(
            "coupons",
            "select=*&code=eq.$encodedCode&is_active=eq.true"
        )
        require(rows.length() > 0) { "অবৈধ কুপন কোড" }
        val coupon = rows.getJSONObject(0)
        val expiry = coupon.optString("expires_at")
        val expired = if (expiry.isBlank()) false else {
            parseIsoMillis(expiry)?.let { it < System.currentTimeMillis() }
                ?: (expiry.take(19) < SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
        }
        require(!expired) { "কুপনের মেয়াদ শেষ" }
        val usageLimit = coupon.optInt("usage_limit", 0)
        require(usageLimit <= 0 || usageLimit > coupon.optInt("used_count", 0)) { "কুপনের ব্যবহার সীমা শেষ" }
        require(subtotal >= coupon.optDouble("min_order", 0.0)) {
            "ন্যূনতম অর্ডার ৳${coupon.optDouble("min_order").roundToInt()}"
        }
        var discount = if (coupon.optString("type") == "percent") {
            (subtotal * coupon.optDouble("value") / 100.0).roundToInt().toDouble()
        } else coupon.optDouble("value")
        if (!coupon.isNull("max_discount")) discount = minOf(discount, coupon.optDouble("max_discount"))
        return discount.coerceIn(0.0, subtotal)
    }

    private fun parseIsoMillis(raw: String): Long? {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(raw)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(raw.take(19))?.time
        }.getOrNull()
    }
}
