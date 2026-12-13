package com.mmbazaar.user.home.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.home.*

class SupabaseHomeRepository(private val api:Supabase):HomeRepository {
 override suspend fun load():HomeContent {
  val banners=api.select("banners","select=*&order=sort_order.asc")
  val products=api.select("products","select=*&order=created_at.desc&limit=20")
  val categories=api.select("categories","select=*&order=sort_order.asc")
  return HomeContent(
   (0 until banners.length()).mapNotNull { i -> banners.optJSONObject(i)?.takeIf { it.optBoolean("is_active",true) }?.let { HomeBanner(it.optString("id"),it.optString("image_url"),it.optString("title"),it.optString("subtitle")) } },
   (0 until products.length()).mapNotNull { i -> products.optJSONObject(i)?.takeIf { it.optBoolean("is_active",true) }?.let { HomeProduct(it.optString("id"),it.optString("title"),it.optDouble("price"),it.optString("image_url"),it.optString("category_id").takeIf(String::isNotBlank)) } },
   (0 until categories.length()).mapNotNull { i -> categories.optJSONObject(i)?.takeIf { it.optBoolean("is_active",true) }?.let { HomeCategory(it.optString("id"),it.optString("name"),it.optString("image_url")) } }
  )
 }
}
