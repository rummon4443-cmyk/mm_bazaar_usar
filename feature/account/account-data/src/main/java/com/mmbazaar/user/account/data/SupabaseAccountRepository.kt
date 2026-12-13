package com.mmbazaar.user.account.data

import com.mmbazaar.user.account.*
import com.mmbazaar.user.core.network.Supabase
import org.json.JSONObject

class SupabaseAccountRepository(private val api:Supabase):AccountRepository {
 override suspend fun getProfile():CustomerProfile? {
  val id=api.userId?:return null
  val rows=api.select("users","select=*&id=eq.$id&limit=1")
  return rows.optJSONObject(0)?.toProfile(id)
 }
 override suspend fun saveProfile(name:String,phone:String,address:String):CustomerProfile {
  val id=api.userId?:error("লগইন প্রয়োজন")
  api.update("users","id=eq.$id",JSONObject().put("name",name.trim()).put("phone",phone.trim()).put("address",address.trim()))
  return getProfile()?:CustomerProfile(id,name.trim(),phone.trim(),api.email.orEmpty(),address.trim(),0)
 }
 override suspend fun getAddresses():List<SavedAddress> {
  val id=api.userId?:return emptyList()
  val rows=api.select("user_addresses","select=*&user_id=eq.$id&order=is_default.desc,created_at.desc")
  return (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i)?.let { SavedAddress(it.optString("id"),it.optString("label"),it.optString("recipient_name"),it.optString("phone"),it.optString("address"),it.optBoolean("is_default")) } }
 }
 private fun JSONObject.toProfile(id:String)=CustomerProfile(id,optString("name"),optString("phone"),optString("email",api.email.orEmpty()),optString("address"),optInt("loyalty_points"))
}
