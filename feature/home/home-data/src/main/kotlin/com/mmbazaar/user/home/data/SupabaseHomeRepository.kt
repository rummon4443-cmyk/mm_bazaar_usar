package com.mmbazaar.user.home.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.home.*

class SupabaseHomeRepository(private val api:Supabase):HomeRepository {
 override suspend fun load():HomeContent {
  val banners=api.select("banners","select=*&is_active=eq.true&order=sort_order.asc")
  val products=api.select("products","select=*&is_active=eq.true&order=created_at.desc&limit=20")
  val categories=api.select("categories","select=*&is_active=eq.true&order=sort_order.asc")
  return HomeContent(
   (0 until banners.length()).mapNotNull { i -> banners.optJSONObject(i)?.let { HomeBanner(it.optString("id"),it.optString("image_url"),it.optString("title"),it.optString("subtitle")) } },
   (0 until products.length()).mapNotNull { i -> products.optJSONObject(i)?.let { HomeProduct(it.optString("id"),it.optString("title"),it.optDouble("price"),it.optString("image_url"),it.optString("category_id").takeIf(String::isNotBlank)) } },
   (0 until categories.length()).mapNotNull { i -> categories.optJSONObject(i)?.let { HomeCategory(it.optString("id"),it.optString("name"),it.optString("image_url")) } }
  )
 }
}
