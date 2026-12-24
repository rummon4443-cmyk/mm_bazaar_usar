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
  val profile=getProfile()?:return emptyList()
  if(profile.address.isBlank()) return emptyList()
  return listOf(SavedAddress("profile-address","ডিফল্ট ঠিকানা",profile.name,profile.phone,profile.address,true))
 }
 private fun JSONObject.toProfile(id:String)=CustomerProfile(id,optString("name"),optString("phone"),optString("email",api.email.orEmpty()),optString("address"),optInt("loyalty_points"),optBoolean("is_blocked"))
}
