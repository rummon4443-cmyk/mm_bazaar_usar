package com.mmbazaar.user.support.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.support.*
import org.json.JSONObject

class SupabaseSupportRepository(private val api:Supabase):SupportRepository {
 override suspend fun getMessages():List<SupportMessage> {
  val uid=api.userId?:return emptyList()
  val rows=api.select("chat_messages","select=*&chat_id=eq.$uid&order=timestamp.asc&limit=100")
  return (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i)?.let { SupportMessage(it.optString("id"),it.optString("sender_id"),it.optString("text"),it.optString("timestamp")) } }
 }
 override suspend fun sendMessage(text:String) {
  val uid=api.userId?:error("লগইন প্রয়োজন")
  val now=java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",java.util.Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())
  val profile=api.select("users","select=name,phone&id=eq.$uid&limit=1").optJSONObject(0)?:JSONObject()
  api.upsert("chats",JSONObject().put("id",uid).put("user_id",uid)
   .put("user_name",profile.optString("name",api.email.orEmpty()))
   .put("phone",profile.optString("phone")).put("email",api.email)
   .put("last_message",text).put("unread_for_admin",true).put("unread_for_user",false).put("updated_at",now))
  api.insert("chat_messages",JSONObject().put("chat_id",uid).put("sender_id",uid).put("text",text).put("timestamp",now))
 }
}
