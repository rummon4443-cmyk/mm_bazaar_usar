package com.mmbazaar.user.reviews.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.reviews.*
import org.json.JSONObject

class SupabaseReviewsRepository(private val api:Supabase):ReviewsRepository {
 override suspend fun getForProduct(productId:String):List<ProductReview> {
  val rows=api.select("reviews","select=*&product_id=eq.$productId&order=created_at.desc&limit=10")
  return (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i)?.let { ProductReview(it.optString("id"),productId,it.optString("user_name"),it.optInt("rating"),it.optString("text").ifBlank { it.optString("review_text").ifBlank { it.optString("comment") } },it.optString("created_at"),it.optString("reply")) } }
 }
 override suspend fun submit(productId:String,rating:Int,text:String) {
  check(!api.userId.isNullOrBlank()) { "রিভিউ দিতে লগইন করুন" }
  val profile=api.select("users","select=name&id=eq.${api.userId}&limit=1")
  val userName=profile.optJSONObject(0)?.optString("name").orEmpty().ifBlank { "গ্রাহক" }
  api.rpc("submit_review_atomic",JSONObject().put("p_product_id",productId).put("p_user_name",userName).put("p_rating",rating).put("p_text",text))
 }
}
