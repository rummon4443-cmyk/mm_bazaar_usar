package com.mmbazaar.user.notifications.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.notifications.*

class SupabaseNotificationsRepository(private val api:Supabase):NotificationsRepository {
 override suspend fun getAll():List<CustomerNotification> {
  val uid=api.userId?:return emptyList()
  val rows=api.select("notifications","select=*&user_id=eq.$uid&order=created_at.desc")
  return (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i)?.let { CustomerNotification(it.optString("id"),it.optString("title"),it.optString("message"),it.optString("created_at"),it.optBoolean("is_read")) } }
 }
 override suspend fun markRead(id:String) { api.update("notifications","id=eq.$id",org.json.JSONObject().put("is_read",true)) }
}
