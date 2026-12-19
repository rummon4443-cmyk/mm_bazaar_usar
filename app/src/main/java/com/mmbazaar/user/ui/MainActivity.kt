package com.mmbazaar.user.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.media.MediaRecorder
import java.io.File
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.snackbar.Snackbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.user.R
import com.mmbazaar.user.data.Supabase
import com.mmbazaar.user.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Fully native Kotlin/XML customer UI. No WebView is used. */
class MainActivity : AppCompatActivity() {
    companion object { private const val VOICE_SEARCH_REQUEST = 731 }
    private lateinit var b: ActivityMainBinding
    private lateinit var api: Supabase
    private val products = mutableListOf<JSONObject>()
    private val categories = mutableListOf<JSONObject>()
    private val banners = mutableListOf<JSONObject>()
    private var generatedBannerView: View? = null
    private val homeAds = mutableListOf<JSONObject>()
    private data class CartLine(val product: JSONObject, var qty: Int, val size: String, val color: String)
    private val cart = linkedMapOf<String, CartLine>()
    private val wishlist = linkedSetOf<String>()
    private var settings = JSONObject()
    private var toggles = JSONObject()
    private var categoryFilter = "all"
    private var minPrice = 0.0
    private var maxPrice = Double.MAX_VALUE
    private var onlyInStock = false
    private var sortMode = "newest"
    private val guestOrderIds = mutableListOf<String>()
    private val guestOrderTokens = mutableMapOf<String, String>()
    private var userData = JSONObject()
    private var chatRecorder: MediaRecorder? = null
    private var chatRecordingFile: File? = null
    private var activeChatReplyToId = ""
    private var activeChatReplyPreview: TextView? = null
    private var activeChatStatusView: TextView? = null
    private var lastChatTypingUpdate = 0L
    private val chatPresenceHandler = Handler(Looper.getMainLooper())
    private var chatPresenceRunnable: Runnable? = null
    private var recordingChatId: String? = null
    private val recordAudioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginChatVoiceRecording() else toast("ভয়েস মেসেজের জন্য মাইক্রোফোন অনুমতি প্রয়োজন")
    }
    private lateinit var productAdapter: ProductAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var flashAdapter: ProductAdapter
    private lateinit var homeRecycler: RecyclerView
    private val prefs by lazy { getSharedPreferences("mmb_user_local", MODE_PRIVATE) }
    private var activeRealtime: StoreRealtime? = null
    private var appliedCoupon = ""
    private var discountPreview = 0.0
    private var bannerIndex = 0
    private var storeLoadInProgress = false
    private var storeReloadPending = false
    private var homeFilteredProducts: List<JSONObject> = emptyList()
    private var homeDisplayedCount = 0
    private val homeInitialBatchSize = 40
    private val homeBatchSize = 40
    private var productServerOffset = 0
    private var productServerHasMore = true
    private var productServerLoading = false
    private var catalogDataChanged: (() -> Unit)? = null
    private val productSelectQuery = "select=id,title,price,old_price,brand,description,category_id,category_review_status,stock,image_url,image_gallery,sizes,colors,variant_stock,is_flash_sale,flash_ends_at,avg_rating,review_count,is_active,created_at&order=created_at.desc,id.asc"
    private var lastBackPressedAt = 0L
    private var isOrderSubmitting = false
    private var isAuthSubmitting = false
    private var profileDialog: AlertDialog? = null
    private var activeMainTab = "home"
    private var activePageBack: (() -> Unit)? = null
    private var initialDeepLinkHandled = false
    private var maintenanceDialog: AlertDialog? = null
    private val bannerSlideHandler = Handler(Looper.getMainLooper())
    private val bannerSlideRunnable = object : Runnable { override fun run() { if (banners.size > 1 && !isFinishing) { bannerIndex = (bannerIndex + 1) % banners.size; showCurrentBanner(); bannerSlideHandler.postDelayed(this, 4500L) } } }
    private var currentZone = "in"
    private var selectedPayment = "cod"
    private var activeChatView: View? = null
    private var activeReviewView: TextView? = null
    private var activeReviewProductId: String? = null
    private val chatNotificationChannelId = "mmb_customer_chat"
    private val refreshHandler = Handler(Looper.getMainLooper())
    private val searchHandler = Handler(Looper.getMainLooper())
    private val flashHandler = Handler(Looper.getMainLooper())
    private var pendingSearchSave: Runnable? = null
    private var searchRequestVersion = 0
    private val smartSearchSynonyms = listOf(
        listOf("ঘড়ি", "ঘড়ি", "watch", "watches", "smartwatch", "clock", "timepiece"),
        listOf("জুতা", "স্যান্ডেল", "স্নিকার", "shoe", "shoes", "sandal", "sandals", "sneaker", "footwear", "boot", "loafer"),
        listOf("চশমা", "সানগ্লাস", "glass", "glasses", "sunglass", "sunglasses", "eyewear"),
        listOf("পারফিউম", "সুগন্ধি", "আতর", "বডি স্প্রে", "perfume", "perfumes", "fragrance", "attar", "spray", "cologne"),
        listOf("ব্যাগ", "মানিব্যাগ", "পার্স", "ব্যাকপ্যাক", "bag", "bags", "purse", "backpack", "wallet", "handbag"),
        listOf("জামা", "শার্ট", "টিশার্ট", "টি-শার্ট", "গেঞ্জি", "প্যান্ট", "পাঞ্জাবি", "shirt", "t-shirt", "tshirt", "polo", "pant", "pants", "panjabi", "jeans", "men", "mens"),
        listOf("শাড়ি", "শাড়ী", "শাড়ি", "থ্রি পিস", "বোরকা", "হিজাব", "কুর্তি", "মহিলা", "মেয়ে", "মেয়ে", "women", "womens", "lady", "ladies", "saree", "kurti", "borka", "hijab", "dress"),
        listOf("বিউটি", "ক্রিম", "ত্বক", "মেকআপ", "লিপস্টিক", "ফেসওয়াশ", "beauty", "skin", "skincare", "cream", "serum", "cosmetic", "cosmetics", "makeup", "facewash"),
        listOf("গয়না", "গয়না", "গহনা", "আংটি", "চুড়ি", "চুরি", "নেকলেস", "jewel", "jewelry", "jewellery", "gold", "ring", "necklace", "bangle", "earring"),
        listOf("মোবাইল", "ফোন", "ইলেকট্রনিক্স", "হেডফোন", "এয়ারবাড", "চার্জার", "mobile", "phone", "electronic", "electronics", "gadget", "gadgets", "headphone", "earbuds", "airpods", "charger", "speaker"),
        listOf("খেলনা", "বাচ্চা", "toy", "toys", "kid", "kids", "baby"),
        listOf("খাতা", "বই", "কলম", "স্টেশনারি", "stationery", "book", "books", "pen", "notebook"),
        listOf("রান্না", "কিচেন", "বোতল", "ফ্লাস্ক", "kitchen", "cook", "cookware", "utensil", "bottle", "flask", "blender"),
        listOf("ঘর", "হোম", "লাইট", "ল্যাম্প", "চাদর", "home", "living", "decor", "furniture", "lamp", "bedsheet"),
        listOf("খাবার", "ফুড", "গ্রোসারি", "food", "grocery", "snack", "honey", "tea"),
        listOf("ব্যায়াম", "ব্যায়াম", "স্বাস্থ্য", "ফিটনেস", "health", "fitness", "gym")
    )
    private val flashTicker = object : Runnable { override fun run() { updateFlashCountdown(); if (!isFinishing) flashHandler.postDelayed(this, 1000L) } }
    private val refreshFallback = object : Runnable { override fun run() { if (!isFinishing) { loadStore(); refreshHandler.postDelayed(this, 300_000L) } } }

    override fun onCreate(savedInstanceState: Bundle?) {
        val dark = getSharedPreferences("mmb_user_local", MODE_PRIVATE).getBoolean("dark_mode", false); AppCompatDelegate.setDefaultNightMode(if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater); setContentView(b.root)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Product details can be opened from Home as well as Catalog.
                val back = activePageBack
                if (back != null) {
                    activePageBack = null
                    back()
                    return
                }
                if (activeMainTab != "home") {
                    showHomeTab()
                    return
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (::homeRecycler.isInitialized && homeRecycler.canScrollVertically(-1)) {
                    homeRecycler.smoothScrollToPosition(0)
                    return
                }
                if (now - lastBackPressedAt <= 2000L) {
                    isEnabled = false
                    finish()
                } else {
                    lastBackPressedAt = now
                    toast("অ্যাপ বন্ধ করতে আবার Back চাপুন")
                }
            }
        })
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val initialLeft = b.root.paddingLeft
        val initialTop = b.root.paddingTop
        val initialRight = b.root.paddingRight
        val initialBottom = b.root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(initialLeft + bars.left, initialTop + bars.top, initialRight + bars.right, initialBottom + bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(b.root)
        createChatNotificationChannel()
        api = Supabase(this); restoreLocal()
        productAdapter = ProductAdapter(mutableListOf(), { wishlist.contains(it) }, ::showProduct, ::quickAdd, ::toggleWish, { toggles.optBoolean("f_p_brand", true) }, { toggles.optBoolean("f_p_oldprice", true) }, ::buyNow, { toggles.optBoolean("f_s_wishlist", true) })
        categoryAdapter = CategoryAdapter(mutableListOf(), ::filterCategory)
        flashAdapter = ProductAdapter(mutableListOf(), { wishlist.contains(it) }, ::showProduct, ::quickAdd, ::toggleWish, { toggles.optBoolean("f_p_brand", true) }, { toggles.optBoolean("f_p_oldprice", true) }, ::buyNow, { toggles.optBoolean("f_s_wishlist", true) })
        b.rvFlash.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        b.rvFlash.setHasFixedSize(true); b.rvFlash.setItemViewCacheSize(3); b.rvFlash.adapter = flashAdapter
        setupHomeProductRecycler()
        b.rvCategories.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        b.rvCategories.setHasFixedSize(true); b.rvCategories.setItemViewCacheSize(3); b.rvCategories.adapter = categoryAdapter
        b.swipeRefresh.setOnRefreshListener { loadStore() }
        b.btnFilter.setIconResource(R.drawable.ic_action_filter)
        b.btnFilter.iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
        b.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = applyFilter()
            override fun afterTextChanged(s: android.text.Editable?) {
                pendingSearchSave?.let { searchHandler.removeCallbacks(it) }
                val term = s?.toString()?.trim().orEmpty()
                if (term.length >= 2) {
                    pendingSearchSave = Runnable { saveRecentSearch(term) }
                    searchHandler.postDelayed(pendingSearchSave!!, 1200L)
                }
                b.tvSearchClear.visibility = if (term.isBlank()) View.GONE else View.VISIBLE
                if (term.isBlank()) renderSearchHistory()
            }
        })
        b.etSearch.setOnFocusChangeListener { _, focused -> if (focused && b.etSearch.text.isNullOrBlank()) renderSearchHistory() }
        b.tvSearchClear.setOnClickListener { b.etSearch.text?.clear(); b.etSearch.requestFocus(); renderSearchHistory() }
        b.tvVoiceSearch.setOnClickListener { startVoiceSearch() }
        b.btnScrollTop.setOnClickListener { homeRecycler.smoothScrollToPosition(0) }
        homeRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                b.btnScrollTop.visibility = if (homeRecycler.canScrollVertically(-1)) View.VISIBLE else View.GONE
                val last = (homeRecycler.layoutManager as? GridLayoutManager)
                    ?.findLastVisibleItemPosition() ?: return
                if (last >= homeDisplayedCount - 6) {
                    appendNextHomeBatch()
                    if (homeDisplayedCount >= homeFilteredProducts.size && productServerHasMore) {
                        loadNextProductPage()
                    }
                }
            }
        })
        renderSearchHistory()
        b.tvStoreName.setOnClickListener { categoryFilter = "all"; b.tvProductHeading.text = "সকল পণ্য"; applyFilter() }
        b.tvHeaderChat.setOnClickListener { openChat() }
        b.tvHeaderWhatsApp.setOnClickListener { openStoreWhatsApp() }
        b.tvTheme.setOnClickListener { val dark = !prefs.getBoolean("dark_mode", false); prefs.edit().putBoolean("dark_mode", dark).apply(); recreate() }
        b.navHome.setOnClickListener { showHomeTab() }
        b.btnFilter.setOnClickListener { showFilters() }
        b.tvProductHeading.setOnClickListener { showCategoryPage() }
        b.navCatalog.setOnClickListener { showCategoryPage() }
        b.navWishlist.setOnClickListener { if(toggles.optBoolean("f_s_wishlist",true)) showWishlist() else toast("পছন্দের তালিকা Admin থেকে বন্ধ রাখা হয়েছে") }
        b.navCart.setOnClickListener { showCart() }
        b.navProfile.setOnClickListener { showProfile() }
        updateHeaderCartCount()
        updateBottomNavigation("home")
        showHomeTab()
        loadStore()
    }

    /**
     * Keep SwipeRefreshLayout's own internal progress view intact.
     * Non-home destinations are rendered in a sibling FrameLayout instead of
     * replacing SwipeRefreshLayout's child, which is not a general-purpose
     * screen container.
     */
    private fun updateBottomNavigation(tab: String) {
        val selectedColor = getColor(R.color.gold_dark)
        val normalColor = getColor(R.color.text_secondary)
        val items = listOf(
            "home" to b.navHome,
            "catalog" to b.navCatalog,
            "wishlist" to b.navWishlist,
            "profile" to b.navProfile
        )
        items.forEach { (key, view) ->
            val active = tab == key
            view.setTextColor(if (active) selectedColor else normalColor)
            view.setBackgroundResource(if (active) R.drawable.bg_nav_item_selected else android.R.color.transparent)
            view.alpha = if (active) 1f else 0.82f
        }
        // The raised center action is Home; Cart now occupies the first slot.
        b.navHome.setTextColor(android.graphics.Color.WHITE)
        b.navHome.setBackgroundResource(R.drawable.bg_nav_cart_button)
        b.navHome.alpha = 1f
        b.navHome.elevation = dpForMainPage(if (tab == "home") 10 else 7).toFloat()
        b.navHome.scaleX = if (tab == "home") 1.04f else 1f
        b.navHome.scaleY = if (tab == "home") 1.04f else 1f
        b.navCart.setTextColor(normalColor)
        b.navCart.setBackgroundResource(android.R.color.transparent)
        b.navCart.alpha = 0.82f
        b.navCart.elevation = 0f
        b.navCart.scaleX = 1f
        b.navCart.scaleY = 1f
    }

    private fun showMainScreen(view: View, tab: String) {
        b.swipeRefresh.isRefreshing = false
        b.swipeRefresh.isEnabled = false
        b.swipeRefresh.visibility = View.GONE
        b.homeSearchBar.visibility = View.GONE
        b.homeSearchHistory.visibility = View.GONE
        b.pageHost.removeAllViews()
        if (view.parent is android.view.ViewGroup) {
            (view.parent as android.view.ViewGroup).removeView(view)
        }
        b.pageHost.addView(view, FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        ))
        b.pageHost.visibility = View.VISIBLE
        activeMainTab = tab
        updateBottomNavigation(tab)
    }

    private fun showHomeTab() {
        b.pageHost.removeAllViews()
        b.pageHost.visibility = View.GONE
        b.swipeRefresh.visibility = View.VISIBLE
        b.swipeRefresh.isRefreshing = false
        b.swipeRefresh.isEnabled = true
        b.homeSearchBar.visibility = View.VISIBLE
        b.homeSearchHistory.visibility = View.VISIBLE
        activeMainTab = "home"
        activePageBack = null
        catalogDataChanged = null
        categoryFilter = "all"
        b.tvProductHeading.text = "সকল পণ্য"
        applyFilter()
        updateBottomNavigation("home")
    }

    private fun createMainPage(title: String, content: View, tab: String, onBack: () -> Unit = { showHomeTab() }): View {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(getColor(R.color.surface_sub)) }
        val toolbar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(8)); setBackgroundColor(getColor(R.color.surface)); elevation = dp(2).toFloat() }
        val heading = TextView(this).apply { text = title; textSize = 19f; setTypeface(null, android.graphics.Typeface.BOLD); setTextColor(getColor(R.color.text_main)); layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f); gravity = Gravity.CENTER_VERTICAL }
        val back = TextView(this).apply { text = ""; gravity = Gravity.CENTER; setTextColor(getColor(R.color.text_main)); setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_action_back, 0, 0, 0); layoutParams = LinearLayout.LayoutParams(dp(42), dp(48)); contentDescription = "পেছনে যান"; setOnClickListener { activePageBack = null; onBack() } }
        toolbar.addView(back); toolbar.addView(heading)
        page.addView(toolbar)
        if (content.parent is android.view.ViewGroup) (content.parent as android.view.ViewGroup).removeView(content)
        page.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        showMainScreen(page, tab)
        activePageBack = onBack
        return page
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "পণ্যের নাম বলুন")
        }
        runCatching { startActivityForResult(intent, VOICE_SEARCH_REQUEST) }
            .onFailure { toast("এই ফোনে ভয়েস সার্চ চালু করা যাচ্ছে না") }
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 735 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val uid = api.userId ?: return
            lifecycleScope.launch {
                runCatching {
                    val mime = contentResolver.getType(uri) ?: "application/octet-stream"
                    val name = contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                    } ?: "attachment"
                    val bytes = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("ফাইল পড়া যায়নি")
                    }
                    val path = api.uploadChatAttachment(uid, name, mime, bytes)
                    val type = when {
                        mime.startsWith("image/") -> "image"
                        mime.startsWith("video/") -> "video"
                        mime.startsWith("audio/") -> "audio"
                        else -> "document"
                    }
                    val now = nowIso()
                    api.upsert("chats", JSONObject().put("id", uid).put("user_id", uid)
                        .put("user_name", userData.optString("name", api.email))
                        .put("phone", userData.optString("phone")).put("email", api.email)
                        .put("last_message", "📎 " + name).put("unread_for_admin", true)
                        .put("unread_for_user", false).put("updated_at", now))
                    api.insert("chat_messages", JSONObject().put("chat_id", uid).put("sender_id", uid)
                        .put("text", "").put("message_type", type).put("attachment_path", path)
                        .put("attachment_name", name).put("attachment_mime", mime)
                        .put("attachment_size", bytes.size).put("timestamp", now))
                    api.update("chats", "id=eq.$uid", JSONObject().put("last_message", "📎 " + name)
                        .put("unread_for_admin", true).put("unread_for_user", false).put("updated_at", now))
                    val target = activeChatView as? LinearLayout
                    if (target != null) loadChat(uid, target)
                    toast("ফাইল পাঠানো হয়েছে")
                }.onFailure { toast(it.message ?: "ফাইল পাঠানো যায়নি") }
            }
            return
        }
        if (requestCode == VOICE_SEARCH_REQUEST && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                b.etSearch.setText(spoken)
                b.etSearch.setSelection(spoken.length)
            } else toast("কথা বোঝা যায়নি")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialDeepLinkHandled = true
        if (intent.getBooleanExtra("open_chat", false)) { intent.removeExtra("open_chat"); openChat() }
        else handleDeepLink(intent)
    }
    override fun onResume() {
        super.onResume()
        startRealtime()
        refreshHandler.removeCallbacks(refreshFallback)
        refreshHandler.postDelayed(refreshFallback, 300_000L)
        flashHandler.removeCallbacks(flashTicker)
        flashHandler.post(flashTicker)
        bannerSlideHandler.removeCallbacks(bannerSlideRunnable)
        if (banners.size > 1) {
            showCurrentBanner()
            bannerSlideHandler.postDelayed(bannerSlideRunnable, 4500L)
        }
    }
    override fun onPause() { refreshHandler.removeCallbacks(refreshFallback); bannerSlideHandler.removeCallbacks(bannerSlideRunnable); flashHandler.removeCallbacks(flashTicker); activeRealtime?.close(); activeRealtime = null; super.onPause() }

    private fun restoreLocal() {
        runCatching { val a = JSONArray(prefs.getString("wishlist", "[]")); for (i in 0 until a.length()) wishlist.add(a.optString(i)) }
        runCatching { val a = JSONArray(prefs.getString("guest_orders", "[]")); for (i in 0 until a.length()) guestOrderIds.add(a.optString(i)) }
        runCatching { val o = JSONObject(prefs.getString("guest_order_tokens", "{}")); val k = o.keys(); while (k.hasNext()) { val id = k.next(); guestOrderTokens[id] = o.optString(id) } }
        runCatching {
            val a = JSONArray(prefs.getString("cart", "[]"))
            for (i in 0 until a.length()) { val r = a.getJSONObject(i); val p = r.getJSONObject("product"); val size = r.optString("size"); val color = r.optString("color"); cart[cartKey(p.optString("id"), size, color)] = CartLine(p, r.optInt("qty", 1), size, color) }
        }
    }
    private fun cartKey(id: String, size: String, color: String) = "$id|$size|$color"
    private fun saveLocal() {
        val a = JSONArray(); cart.values.forEach { a.put(JSONObject().put("product", it.product).put("qty", it.qty).put("size", it.size).put("color", it.color)) }
        prefs.edit().putString("cart", a.toString()).putString("wishlist", JSONArray(wishlist.toList()).toString()).putString("guest_orders", JSONArray(guestOrderIds).toString()).putString("guest_order_tokens", JSONObject().apply { guestOrderTokens.forEach { (id, token) -> put(id, token) } }.toString()).apply()
        updateHeaderCartCount()
    }

    private fun updateHeaderCartCount() {
        if (!::b.isInitialized) return
        b.navWishlist.text = "পছন্দ (${wishlist.size})"
    }

    private fun openStoreWhatsApp() {
        val number = settings.optString("whatsapp").ifBlank { settings.optString("phone") }.filter { it.isDigit() }
        if (number.isBlank()) { toast("WhatsApp নম্বর সেট করা নেই"); return }
        val uri = Uri.parse("https://wa.me/88${number.removePrefix("88")}")
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }.onFailure { toast("WhatsApp খোলা যায়নি") }
    }

    private fun defaultStoreSettings() = JSONObject()
        .put("store_name", "MM BAZAAR")
        .put("phone", "01937175424")
        .put("whatsapp", "01937175424")
        .put("marquee", "⚡ MM BAZAAR — আপনার বিশ্বস্ত অনলাইন শপ")
        .put("del_in", 60)
        .put("del_out", 120)
        .put("tax", 0)
        .put("min_order", 0)
        .put("free_delivery_threshold", 0)
        .put("bkash", "01937175424")
        .put("nagad", "01937175424")
        .put("bkash_on", true)
        .put("nagad_on", true)
        .put("cod_on", true)
        .put("maintenance", false)

    private fun defaultFeatureToggles() = JSONObject()
        .put("f_p_brand", true)
        .put("f_p_size", true)
        .put("f_p_color", true)
        .put("f_p_oldprice", true)
        .put("f_s_flash_sale", true)
        .put("f_s_wishlist", true)
        .put("f_s_hide_out_stock", false)
        .put("f_s_banners", true)
        .put("f_s_marquee_notice", true)
        .put("f_s_guest_checkout", true)
        .put("f_s_wa_checkout", true)

    private fun mergeRemoteConfig(defaults: JSONObject, remote: JSONObject?): JSONObject {
        val merged = JSONObject(defaults.toString())
        if (remote != null) {
            val keys = remote.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                merged.put(key, remote.get(key))
            }
        }
        return merged
    }

    private fun loadStore() {
        if (storeLoadInProgress) { storeReloadPending = true; return }
        storeLoadInProgress = true
        lifecycleScope.launch {
        b.swipeRefresh.isRefreshing = true
        try {
            val s = api.select("settings", "select=*")
            settings = mergeRemoteConfig(defaultStoreSettings(), null)
            toggles = mergeRemoteConfig(defaultFeatureToggles(), null)
            for (i in 0 until s.length()) {
                val row = s.getJSONObject(i)
                when (row.optString("id")) {
                    "global_config" -> settings = mergeRemoteConfig(defaultStoreSettings(), row.optJSONObject("data"))
                    "feature_toggles" -> toggles = mergeRemoteConfig(defaultFeatureToggles(), row.optJSONObject("data"))
                }
            }
            applyAdminVisibility()
            val c=api.select("categories", "select=*&order=sort_order.asc"); categories.clear(); for(i in 0 until c.length()) if(c.getJSONObject(i).optBoolean("is_active",true)) categories.add(c.getJSONObject(i)); categoryAdapter.replace(categories)
            val ba=api.select("banners", "select=*&order=sort_order.asc"); banners.clear(); for(i in 0 until ba.length()) if(ba.getJSONObject(i).optBoolean("is_active",true)) banners.add(ba.getJSONObject(i))
            products.clear()
            productServerOffset = 0
            productServerHasMore = true
            productServerLoading = false
            val firstPage = api.selectPage("products", productSelectQuery, 0, homeInitialBatchSize)
            productServerOffset = firstPage.length()
            productServerHasMore = firstPage.length() == homeInitialBatchSize
            for (index in 0 until firstPage.length()) {
                val product = firstPage.getJSONObject(index)
                if (product.optBoolean("is_active", true) &&
                    (!toggles.optBoolean("f_s_hide_out_stock", false) || availableStock(product, "", "") > 0)
                ) products.add(product)
            }
            applyFilter()
            val flash = products.filter { p -> p.optBoolean("is_flash_sale", false) && (p.optString("flash_ends_at").isBlank() || p.optString("flash_ends_at").take(19) > SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.US).format(Date())) }
            b.flashSection.visibility = if (flash.isNotEmpty() && toggles.optBoolean("f_s_flash_sale", true)) View.VISIBLE else View.GONE
            flashAdapter.replace(flash)
            updateFlashCountdown()
            val noticeText = if(settings.optBoolean("maintenance",false)) "দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে" else settings.optString("marquee").trim()
            b.tvNotice.text = noticeText
            b.tvNotice.visibility = if(toggles.optBoolean("f_s_marquee_notice",true) && noticeText.isNotBlank()) View.VISIBLE else View.GONE
            b.tvNotice.isSingleLine = true
            b.tvNotice.ellipsize = TextUtils.TruncateAt.MARQUEE
            b.tvNotice.marqueeRepeatLimit = -1
            b.tvNotice.isSelected = true
            renderRecentlyViewed()
            b.tvStoreName.text = settings.optString("store_name", "MM BAZAAR").ifBlank { "MM BAZAAR" }
            b.tvStoreTagline.text = settings.optString("tagline").ifBlank { settings.optString("store_tagline").ifBlank { "আপনার বিশ্বস্ত শপ" } }
            val bannersOn=toggles.optBoolean("f_s_banners",true) && banners.isNotEmpty()
            b.ivBanner.visibility=if(bannersOn) View.VISIBLE else View.GONE
            b.tvBanner.visibility=View.GONE
            b.bannerDots.visibility=if(bannersOn && banners.size > 1) View.VISIBLE else View.GONE
            b.tvBanner.text=banners.firstOrNull()?.optString("title")?.ifBlank { settings.optString("store_name","MM BAZAAR") } ?: settings.optString("store_name","MM BAZAAR")
            if(bannersOn) {
                bannerIndex = 0
                showCurrentBanner()
                bannerSlideHandler.removeCallbacks(bannerSlideRunnable)
                bannerSlideHandler.postDelayed(bannerSlideRunnable, 4500L)
                b.ivBanner.isClickable = false
                b.tvBanner.isClickable = false
                var bannerDownX = 0f
                b.bannerFrame.setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> { bannerDownX = event.x; true }
                        MotionEvent.ACTION_UP -> {
                            val delta = event.x - bannerDownX
                            if (kotlin.math.abs(delta) > 45 && banners.size > 1) {
                                bannerIndex = (bannerIndex + (if (delta < 0) 1 else -1) + banners.size) % banners.size
                                showCurrentBanner()
                            } else {
                                val url = banners.getOrNull(bannerIndex)?.optString("link_url").orEmpty().trim()
                                when {
                                    url.startsWith("http://") || url.startsWith("https://") ->
                                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            .onFailure { toast("ব্যানারের লিংক খোলা যায়নি") }
                                    url.startsWith("mmbazaar://catalog") -> showCategoryPage()
                                    url.startsWith("mmbazaar://home") -> showHomeTab()
                                    else -> showCategoryPage()
                                }
                            }
                            true
                        }
                        else -> true
                    }
                }
            } else {
                bannerSlideHandler.removeCallbacks(bannerSlideRunnable)
                b.bannerFrame.setOnTouchListener(null)
            }
            if(api.userId!=null) { refreshUserData(); refreshChatBadge() } else { b.tvHeaderChat.text="" }
            applyFilter()
            if (intent.getBooleanExtra("open_chat", false)) { intent.removeExtra("open_chat"); openChat() }
            else if (!initialDeepLinkHandled) { initialDeepLinkHandled = true; handleDeepLink(intent) }
        } catch(e:Exception) { toast("ডেটা লোড হয়নি: ${e.message}") } finally {
            b.swipeRefresh.isRefreshing = false
            storeLoadInProgress = false
            if (storeReloadPending && !isFinishing) {
                storeReloadPending = false
                refreshHandler.postDelayed({ if (!isFinishing) loadStore() }, 500L)
            }
        }
    } }

    private fun applyAdminVisibility() {
        b.tvHeaderWhatsApp.visibility = if (toggles.optBoolean("f_s_wa_checkout", true)) View.VISIBLE else View.GONE
        b.navWishlist.visibility = if (toggles.optBoolean("f_s_wishlist", true)) View.VISIBLE else View.GONE
        if (settings.optBoolean("maintenance", false)) {
            if (maintenanceDialog?.isShowing != true && !isFinishing) {
                maintenanceDialog = AlertDialog.Builder(this)
                    .setTitle("দোকান সাময়িক বন্ধ")
                    .setMessage("দোকানটি বর্তমানে রক্ষণাবেক্ষণে আছে। Admin চালু না করা পর্যন্ত অ্যাপ ব্যবহার করা যাবে না।")
                    .setCancelable(false)
                    .create().also { dialog -> dialog.setOnDismissListener { maintenanceDialog = null }; dialog.show() }
            }
        } else {
            maintenanceDialog?.dismiss()
            maintenanceDialog = null
        }
    }

    private fun startRealtime() {
        activeRealtime?.close()
        activeRealtime = StoreRealtime(api) { table ->
            runOnUiThread {
                when (table) {
                    "products", "categories", "banners", "coupons", "settings" -> loadStore()
                    "users" -> refreshUserData()
                    "chats", "chat_messages" -> {
                        refreshChatBadge()
                        val view = activeChatView
                        val uid = api.userId
                        if (view is LinearLayout && uid != null) loadChat(uid, view)
                        else if (table == "chat_messages") notifyLatestIncomingChatMessage()
                    }
                    "reviews" -> {
                        val productId = activeReviewProductId
                        val view = activeReviewView
                        if (productId != null && view != null) loadProductReviews(productId, view)
                    }
                    else -> refreshChatBadge()
                }
            }
        }.also { it.connect() }
    }
    private fun refreshUserData() {
        lifecycleScope.launch {
            runCatching {
                val u = api.select("users", "select=*&id=eq.${api.userId}")
                if (u.length() > 0) userData = u.getJSONObject(0)
                if (userData.optBoolean("is_blocked", false)) {
                    api.signOut()
                    userData = JSONObject()
                    b.tvHeaderChat.text = ""
                    toast("আপনার অ্যাকাউন্টটি Admin থেকে ব্লক করা হয়েছে")
                } else refreshChatBadge()
            }
        }
    }

    private fun loadProductReviews(productId: String, target: TextView) {
        lifecycleScope.launch {
            runCatching {
                val rows = api.select("reviews", "select=*&product_id=eq.${Uri.encode(productId)}&order=created_at.desc&limit=10")
                target.text = if (rows.length() == 0) "এখনো কোনো রিভিউ নেই — প্রথম রিভিউটি আপনিই দিন!" else
                    (0 until rows.length()).joinToString("\n\n") { index ->
                        val review = rows.getJSONObject(index)
                        val stars = "★".repeat(review.optInt("rating").coerceIn(0, 5))
                        val reply = review.optString("reply").takeIf { it.isNotBlank() }?.let { "\n🛍️ দোকানের উত্তর: $it" }.orEmpty()
                        "${review.optString("user_name").ifBlank { "গ্রাহক" }}  $stars\n${review.optString("text")}$reply"
                    }
            }.onFailure { target.text = "রিভিউ লোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।" }
        }
    }

    private fun renderRecentlyViewed() {
        val target = b.recentContainer; target.removeAllViews()
        val ids = runCatching { val a = JSONArray(prefs.getString("recent_products", "[]")); (0 until a.length()).map { a.optString(it) } }.getOrDefault(emptyList())
        val recent = ids.mapNotNull { id -> products.firstOrNull { it.optString("id") == id } }.take(6)
        recent.forEach { p ->
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = getDrawable(R.drawable.bg_card); setPadding(8,8,8,8); layoutParams = LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * .36f).toInt(), -2).apply { setMargins(6,4,6,8) }; setOnClickListener { showProduct(p) } }
            val image = ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 104); scaleType = ImageView.ScaleType.CENTER_CROP; load(p.optString("image_url").ifBlank { null }) { placeholder(R.drawable.bg_card); error(R.drawable.bg_card) } }
            card.addView(image)
            card.addView(TextView(this).apply { text = p.optString("title"); maxLines = 2; textSize = 12f; setTextColor(getColor(R.color.text_main)); setPadding(2,6,2,2) })
            card.addView(TextView(this).apply { text = "৳${money(p.optDouble("price"))}"; textSize = 13f; setTextColor(getColor(R.color.gold_dark)); setPadding(2,2,2,2) })
            target.addView(card)
        }
        b.recentSection.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
    }


    private fun saveRecentSearch(term: String) {
        val old = runCatching { JSONArray(prefs.getString("recent_searches", "[]")) }.getOrElse { JSONArray() }
        val items = (0 until old.length()).map { old.optString(it) }.filter { !it.equals(term, true) }.toMutableList()
        items.add(0, term); val saved = JSONArray(); items.take(6).forEach { saved.put(it) }; prefs.edit().putString("recent_searches", saved.toString()).apply(); renderSearchHistory()
    }
    private fun renderSearchHistory() {
        val target=b.searchHistoryContainer; target.removeAllViews()
        val a=runCatching { JSONArray(prefs.getString("recent_searches", "[]")) }.getOrElse { JSONArray() }
        if(a.length()==0 || !b.etSearch.hasFocus() || !b.etSearch.text.isNullOrBlank()){ target.parent?.let { (it as? View)?.visibility=View.GONE }; return }
        for(i in 0 until a.length()) { val term=a.optString(i); val chip=TextView(this).apply { text=term; setPadding(18,9,18,9); setTextColor(getColor(R.color.text_main)); background=getDrawable(R.drawable.bg_card); layoutParams=LinearLayout.LayoutParams(-2,-2).apply{setMargins(4,0,4,0)}; setOnClickListener { b.etSearch.setText(term); b.etSearch.setSelection(term.length); b.etSearch.clearFocus(); target.parent?.let{(it as? View)?.visibility=View.GONE} } }; target.addView(chip) }
        val clear=TextView(this).apply { text="সব মুছুন"; setPadding(14,9,14,9); setTextColor(getColor(R.color.danger)); setOnClickListener { prefs.edit().remove("recent_searches").apply(); renderSearchHistory() } }; target.addView(clear)
        target.parent?.let { (it as? View)?.visibility=View.VISIBLE }
    }
    private fun updateFlashCountdown() {
        val now=System.currentTimeMillis()
        val next=products.filter{it.optBoolean("is_flash_sale",false)}.mapNotNull{p->p.optString("flash_ends_at").takeIf{it.isNotBlank()}?.let{ raw -> parseIsoMillis(raw)?.let{it to p} }}.filter{it.first>now}.minByOrNull{it.first}
        if(next==null){ b.tvFlashCountdown.text="বিশেষ ফ্ল্যাশ অফার"; return }
        val millis=next.first-now
        if(millis<=0){ b.tvFlashCountdown.text="ফ্ল্যাশ সেলের সময় শেষ"; return }
        val sec=millis/1000; val days=sec/86400; val hours=(sec%86400)/3600; val mins=(sec%3600)/60; val seconds=sec%60
        b.tvFlashCountdown.text="সময় বাকি: ${if(days>0)"${days} দিন " else ""}${String.format(Locale.US,"%02d:%02d:%02d",hours,mins,seconds)}"
    }
    private fun parseIsoMillis(raw:String):Long? {
        val formats=listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mm:ss.SSS'Z'","yyyy-MM-dd'T'HH:mm:ss'Z'")
        for(pattern in formats){ val parsed=runCatching{SimpleDateFormat(pattern,Locale.US).apply{timeZone=java.util.TimeZone.getTimeZone("UTC")}.parse(raw)?.time}.getOrNull(); if(parsed!=null)return parsed }
        return null
    }
    private fun showImageZoom(url: String, gallery: List<String>) {
        if (url.isBlank()) return
        val urls = gallery.filter(String::isNotBlank).distinct().ifEmpty { listOf(url) }
        var index = urls.indexOf(url).coerceAtLeast(0)
        val density = resources.displayMetrics.density
        val zoomMatrix = android.graphics.Matrix()
        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.MATRIX
            setBackgroundColor(android.graphics.Color.BLACK)
            contentDescription = "বড় করে পণ্যের ছবি দেখুন"
            load(urls[index]) { crossfade(true) }
            zoomMatrix.reset()
            this.imageMatrix = zoomMatrix
        }
        val counter = TextView(this).apply {
            setTextColor(android.graphics.Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding((12*density).toInt(), (8*density).toInt(), (12*density).toInt(), (8*density).toInt())
            setBackgroundColor(0x66000000)
        }
        val close = TextView(this).apply {
            text = "✕"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            contentDescription = "ছবি বন্ধ করুন"
            setBackgroundColor(0x66000000)
        }
        val frame = FrameLayout(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        frame.addView(image, FrameLayout.LayoutParams(-1, -1))
        frame.addView(counter, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = (18*density).toInt() })
        frame.addView(close, FrameLayout.LayoutParams((48*density).toInt(), (48*density).toInt(), Gravity.TOP or Gravity.END).apply { topMargin = (12*density).toInt(); marginEnd = (12*density).toInt() })
        var scale = 1f
        fun fitImage() {
            val drawable = image.drawable ?: return
            val viewWidth = image.width.toFloat()
            val viewHeight = image.height.toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f || drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return
            val fit = minOf(viewWidth / drawable.intrinsicWidth, viewHeight / drawable.intrinsicHeight)
            zoomMatrix.reset()
            zoomMatrix.setScale(fit, fit)
            zoomMatrix.postTranslate((viewWidth - drawable.intrinsicWidth * fit) / 2f, (viewHeight - drawable.intrinsicHeight * fit) / 2f)
            image.imageMatrix = zoomMatrix
            scale = 1f
            image.invalidate()
        }
        fun resetZoom() = fitImage()
        fun showIndex() {
            image.load(urls[index]) {
                crossfade(true)
                listener(onSuccess = { _, _ -> image.post { fitImage() } })
            }
            counter.text = "${index + 1} / ${urls.size}"
            counter.visibility = if (urls.size > 1) View.VISIBLE else View.GONE
        }
        val dialog = AlertDialog.Builder(this).setView(frame).create()
        close.setOnClickListener { dialog.dismiss() }
        var downX = 0f
        var downY = 0f
        var lastX = 0f
        var lastY = 0f
        var previousTap = 0L
        val scaleDetector = android.view.ScaleGestureDetector(this, object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                val next = (scale * detector.scaleFactor).coerceIn(1f, 5f)
                val factor = next / scale
                zoomMatrix.postScale(factor, factor, detector.focusX, detector.focusY)
                scale = next
                image.imageMatrix = zoomMatrix
                return true
            }
        })
        image.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; downY = event.y; lastX = event.x; lastY = event.y; true }
                MotionEvent.ACTION_POINTER_DOWN -> true
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress && scale > 1.01f && event.pointerCount == 1) {
                        zoomMatrix.postTranslate(event.x - lastX, event.y - lastY)
                        image.imageMatrix = zoomMatrix
                    }
                    lastX = event.x; lastY = event.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - previousTap < 320L) {
                        if (scale > 1.01f) { scale = 1f; resetZoom() }
                        else { scale = 2.5f; zoomMatrix.postScale(2.5f, 2.5f, event.x, event.y); image.imageMatrix = zoomMatrix }
                        previousTap = 0L
                    } else {
                        previousTap = now
                        val dx = event.x - downX
                        if (scale <= 1.01f && urls.size > 1 && kotlin.math.abs(dx) > 70f) {
                            index = (index + (if (dx < 0) 1 else -1) + urls.size) % urls.size
                            showIndex()
                        }
                    }
                    true
                }
                else -> true
            }
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.black)
            setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.MATCH_PARENT)
            decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        }
        showIndex()
    }
    private fun handleDeepLink(i:Intent?) {
        val uri=i?.data ?: return
        val page=(uri.getQueryParameter("go") ?: uri.getQueryParameter("page") ?: if(uri.host=="product")"product" else "").lowercase()
        val pid=uri.getQueryParameter("p") ?: uri.getQueryParameter("id") ?: uri.lastPathSegment?.takeIf{page=="product"}
        when(page){"home"->{categoryFilter="all";applyFilter()};"category","products"->showCategoryPage();"cart"->showCart();"wishlist"->showWishlist();"profile"->showProfile();"product"->if(!pid.isNullOrBlank())openProductById(pid)}
        if(!pid.isNullOrBlank() && page!="product") openProductById(pid)
    }
    private fun openProductById(id:String) { val p=products.firstOrNull{it.optString("id")==id}; if(p!=null) showProduct(p) else lifecycleScope.launch { runCatching { val a=api.select("products","select=id,title,price,old_price,brand,description,category_id,stock,image_url,image_gallery,sizes,colors,variant_stock,is_flash_sale,flash_ends_at,avg_rating,review_count,is_active,created_at&id=eq.${Uri.encode(id)}&limit=1"); if(a.length()>0) showProduct(a.getJSONObject(0)) else toast("পণ্যটি খুঁজে পাওয়া যায়নি") }.onFailure{toast("পণ্য লোড হয়নি: ${it.message}")} } }

    private fun showCurrentBanner() {
        val item = banners.getOrNull(bannerIndex) ?: return
        val imageValue = item.optString("image_url").trim()
        generatedBannerView?.let { b.bannerFrame.removeView(it) }
        generatedBannerView = null

        // The 20 seeded campaign banners use category-matched catalogue photography.
        // A real image URL saved by Admin still takes precedence.
        val imageUrl = if (imageValue.startsWith("mmbazaar-banner://")) {
            resolveBannerImage(item)
        } else {
            imageValue
        }
        b.ivBanner.visibility = View.GONE
        b.tvBanner.visibility = View.GONE
        val photoBanner = createPhotoBanner(item, imageUrl)
        generatedBannerView = photoBanner
        b.bannerFrame.addView(photoBanner, 0, FrameLayout.LayoutParams(-1, -1))

        b.bannerDots.removeAllViews()
        if (banners.size > 1) {
            banners.indices.forEach { index ->
                val dot = TextView(this).apply {
                    text = if (index == bannerIndex) "●" else "○"
                    textSize = 11f
                    setTextColor(android.graphics.Color.WHITE)
                    setPadding(5, 0, 5, 0)
                    setOnClickListener { bannerIndex = index; showCurrentBanner() }
                }
                b.bannerDots.addView(dot)
            }
            b.bannerDots.visibility = View.VISIBLE
        } else {
            b.bannerDots.visibility = View.GONE
        }
        b.bannerDots.bringToFront()
    }

    private fun resolveBannerImage(item: JSONObject): String {
        val order = item.optInt("sort_order", bannerIndex + 1)
        val preferredCategories = when (order) {
            1 -> listOf("man fashion", "women fashion", "mobile")
            2 -> listOf("bags", "women fashion", "shoes")
            3 -> listOf("mobile", "electronics", "watches")
            4 -> listOf("women fashion", "man fashion")
            5 -> listOf("man fashion", "shoes")
            6 -> listOf("personal care", "beauty", "jewelry")
            7 -> listOf("man fashion", "shoes", "watches")
            8 -> listOf("home", "kitchen", "women fashion")
            9 -> listOf("mobile", "electronics")
            10 -> listOf("kitchen", "home appliances", "home & living")
            11 -> listOf("sports", "bags", "mobile")
            12 -> listOf("jewelry", "watches", "beauty")
            13 -> listOf("man fashion", "shoes")
            14 -> listOf("women fashion", "bags")
            15 -> listOf("kitchen", "home appliances", "electronics")
            16 -> listOf("baby fashion", "books", "home")
            17 -> listOf("baby fashion", "bags", "women fashion")
            18 -> listOf("watches", "jewelry", "man fashion")
            19 -> listOf("mobile", "women fashion", "man fashion")
            else -> listOf("bags", "mobile", "electronics")
        }
        val safeProducts = products.filter { product ->
            val title = product.optString("title").lowercase(Locale.ROOT)
            val image = product.optString("image_url").trim()
            image.startsWith("http") &&
                !title.contains("penis") &&
                !title.contains("adult") &&
                !title.contains("sex")
        }
        val preferred = safeProducts.filter { product ->
            val categoryId = product.optString("category_id")
            val categoryName = categories.firstOrNull {
                it.optString("id") == categoryId
            }?.optString("name").orEmpty().lowercase(Locale.ROOT)
            preferredCategories.any { categoryName.contains(it) }
        }
        val choices = if (preferred.isNotEmpty()) preferred else safeProducts
        if (choices.isEmpty()) return ""
        return choices[(order - 1).coerceAtLeast(0) % choices.size].optString("image_url")
    }

    private fun createPhotoBanner(item: JSONObject, imageUrl: String): View {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val headlineText = item.optString("title").ifBlank {
            settings.optString("store_name", "MM BAZAAR")
        }
        val order = item.optInt("sort_order", bannerIndex + 1)
        val kind = item.optString("image_url").substringAfter("mmbazaar-banner://", "signature")
        val subtitleText = when (kind) {
            "collection" -> "নতুন ট্রেন্ড, নতুন পছন্দ। সব এক জায়গায়।"
            "deals" -> "পছন্দের পণ্যে দারুণ সাশ্রয়, প্রতিদিন।"
            else -> if (order == 20) "নির্ভরযোগ্য পণ্য, সহজ অনলাইন কেনাকাটা।"
                else "আপনার প্রতিদিনের পছন্দ, আরও সুন্দর দামে।"
        }
        val root = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(0xFF17243A.toInt())
            }
            clipToOutline = true
            contentDescription = headlineText
        }
        val photo = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            if (imageUrl.isNotBlank()) {
                load(imageUrl) { crossfade(false) }
            }
        }
        root.addView(photo, FrameLayout.LayoutParams(-1, -1))

        val shade = View(this).apply {
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xE6101929.toInt(), 0xA6101929.toInt(), 0x12101929)
            ).apply { cornerRadius = dp(16).toFloat() }
        }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(88), dp(22))
        }
        val heading = TextView(this).apply {
            text = headlineText
            textSize = 16f
            maxLines = 2
            includeFontPadding = false
            setLineSpacing(0f, 1.02f)
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(android.graphics.Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        content.addView(heading)

        val description = TextView(this).apply {
            text = subtitleText
            textSize = 10f
            maxLines = 2
            includeFontPadding = false
            setTextColor(0xFFE8EEF5.toInt())
            setLineSpacing(dp(1).toFloat(), 1f)
            setPadding(0, dp(5), 0, 0)
        }
        content.addView(description)

        val cta = TextView(this).apply {
            text = "এখনই দেখুন  ›"
            textSize = 8.5f
            letterSpacing = 0.03f
            setTextColor(0xFF17243A.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(0xFFFFD36A.toInt())
            }
        }
        content.addView(cta, LinearLayout.LayoutParams(-2, -2).apply {
            topMargin = dp(8)
        })
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        return root
    }

    private fun smartSearchTokens(raw: String): List<String> {
        val normalized = raw.lowercase(Locale.ROOT).trim().normalizeNfc()
        if (normalized.isBlank()) return emptyList()
        val tokens = linkedSetOf(normalized)
        smartSearchSynonyms.forEach { group ->
            val normalizedGroup = group.map { it.normalizeNfc() }
            if (normalizedGroup.any { it.contains(normalized) || (normalized.length >= 2 && normalized.contains(it)) }) tokens.addAll(normalizedGroup)
        }
        return tokens.toList()
    }

    private fun String.normalizeNfc(): String = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFC)

    private fun applyFilter(keepDisplayedCount: Boolean = false) {
        val q = b.etSearch.text?.toString()?.trim().orEmpty()
        val tokens = smartSearchTokens(q)
        val requestVersion = ++searchRequestVersion
        val productSnapshot = products.toList()
        val categorySnapshot = categories.toList()
        val selectedCategory = categoryFilter
        val selectedMinPrice = minPrice
        val selectedMaxPrice = maxPrice
        val stockOnly = onlyInStock
        val selectedSort = sortMode
        lifecycleScope.launch {
            val rankedIds = if (q.isNotBlank()) runCatching {
                val args = JSONObject()
                    .put("p_query", q)
                    .put("p_limit", 500)
                    .put("p_offset", 0)
                    .put("p_category_id", if (selectedCategory == "all") JSONObject.NULL else selectedCategory)
                    .put("p_min_price", if (selectedMinPrice > 0) selectedMinPrice else JSONObject.NULL)
                    .put("p_max_price", if (selectedMaxPrice < Double.MAX_VALUE) selectedMaxPrice else JSONObject.NULL)
                    .put("p_in_stock_only", stockOnly)
                val rows = JSONArray(api.rpc("mmb_search_products", args))
                (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.optString("product_id")?.takeIf(String::isNotBlank) }
            }.getOrNull() else null
            if (requestVersion != searchRequestVersion || isFinishing) return@launch
            val list = withContext(Dispatchers.Default) {
                val byId = productSnapshot.associateBy { it.optString("id") }
                val ranked = rankedIds?.mapNotNull { byId[it] }
                val source = ranked ?: productSnapshot.filter { product ->
                    val categoryName = categorySnapshot.firstOrNull { it.optString("id") == product.optString("category_id") }?.optString("name").orEmpty()
                    val haystack = listOf(product.optString("title"), product.optString("brand"), product.optString("description"), categoryName, product.optString("price")).joinToString(" ").lowercase(Locale.ROOT).normalizeNfc()
                    tokens.isEmpty() || tokens.any { haystack.contains(it) }
                }
                val filtered = source.filter { product ->
                    val price = product.optDouble("price")
                    (selectedCategory == "all" || product.optString("category_id") == selectedCategory) &&
                        price >= selectedMinPrice && price <= selectedMaxPrice &&
                        (!stockOnly || availableStock(product, "", "") > 0)
                }.toMutableList()
                if (ranked == null) {
                    when (selectedSort) {
                        "price_asc" -> filtered.sortBy { it.optDouble("price") }
                        "price_desc" -> filtered.sortByDescending { it.optDouble("price") }
                        else -> filtered.sortByDescending { it.optString("created_at") }
                    }
                } else {
                    when (selectedSort) {
                        "price_asc" -> filtered.sortBy { it.optDouble("price") }
                        "price_desc" -> filtered.sortByDescending { it.optDouble("price") }
                    }
                }
                filtered
            }
            if (requestVersion != searchRequestVersion || isFinishing) return@launch
            homeFilteredProducts = list
            homeDisplayedCount = minOf(
                list.size,
                if (keepDisplayedCount) maxOf(homeDisplayedCount, homeInitialBatchSize)
                else homeInitialBatchSize
            )
            productAdapter.replace(list.take(homeDisplayedCount))
            b.tvProductCount.text = "${list.size} টি পণ্য"
            b.tvEmpty.text = "কোনো পণ্য পাওয়া যায়নি"
            b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            if (q.isNotBlank() && productServerHasMore && !productServerLoading) {
                loadNextProductPage()
            }
        }
    }

    private fun appendNextHomeBatch() {
        if (homeDisplayedCount >= homeFilteredProducts.size) return
        val end = minOf(homeDisplayedCount + homeBatchSize, homeFilteredProducts.size)
        productAdapter.append(homeFilteredProducts.subList(homeDisplayedCount, end))
        homeDisplayedCount = end
    }

    private fun loadNextProductPage() {
        if (productServerLoading || !productServerHasMore || isFinishing) return
        productServerLoading = true
        lifecycleScope.launch {
            try {
                val page = api.selectPage("products", productSelectQuery, productServerOffset, homeBatchSize)
                productServerOffset += page.length()
                productServerHasMore = page.length() == homeBatchSize
                for (index in 0 until page.length()) {
                    val product = page.getJSONObject(index)
                    if (product.optBoolean("is_active", true) &&
                        (!toggles.optBoolean("f_s_hide_out_stock", false) || availableStock(product, "", "") > 0)
                    ) products.add(product)
                }
                if (page.length() > 0) {
                    val flash = products.filter { product ->
                        product.optBoolean("is_flash_sale", false) &&
                            (product.optString("flash_ends_at").isBlank() ||
                                product.optString("flash_ends_at").take(19) >
                                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
                    }
                    flashAdapter.replace(flash)
                    applyFilter(keepDisplayedCount = true)
                    catalogDataChanged?.invoke()
                }
            } catch (error: Exception) {
                toast("আরও পণ্য লোড করা যায়নি: ${error.message}")
            } finally {
                productServerLoading = false
                if (!isFinishing) {
                    val homeSearchActive = activeMainTab == "home" && b.etSearch.text?.toString()?.isNotBlank() == true
                    if (homeSearchActive && productServerHasMore) {
                        homeRecycler.post { loadNextProductPage() }
                    } else {
                        catalogDataChanged?.invoke()
                    }
                }
            }
        }
    }

    /**
     * Home uses one virtualized vertical RecyclerView. The former page content
     * becomes a full-span header, while product cards are recycled grid items.
     */
    private fun setupHomeProductRecycler() {
        val scroll = b.mainScroll
        val header = scroll.getChildAt(0) as? LinearLayout
            ?: throw IllegalStateException("Home content header is missing")
        header.removeView(b.rvProducts)
        val parent = scroll.parent as? android.view.ViewGroup
            ?: throw IllegalStateException("Home scroll parent is missing")
        val index = parent.indexOfChild(scroll)
        parent.removeView(scroll)
        homeRecycler = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = if (position == 0) 2 else 1
                }
            }
            setHasFixedSize(false)
            setItemViewCacheSize(4)
            itemAnimator = null
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            adapter = androidx.recyclerview.widget.ConcatAdapter(SingleViewAdapter(header), productAdapter)
        }
        parent.addView(homeRecycler, index, android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        ))
    }

    private fun showFilters() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)}
        val min=EditText(this).apply{hint="সর্বনিম্ন দাম";inputType=InputType.TYPE_CLASS_NUMBER;setText(if(minPrice>0)minPrice.toInt().toString() else "");styleFormField(this)}
        val max=EditText(this).apply{hint="সর্বোচ্চ দাম";inputType=InputType.TYPE_CLASS_NUMBER;setText(if(maxPrice<Double.MAX_VALUE)maxPrice.toInt().toString() else "");styleFormField(this)}
        val stock=CheckBox(this).apply{text="শুধু স্টকে থাকা পণ্য";isChecked=onlyInStock}
        val sort=Spinner(this).apply{adapter=spinnerAdapter(listOf("নতুন আগে","দাম কম থেকে বেশি","দাম বেশি থেকে কম"));setSelection(when(sortMode){"price_asc"->1;"price_desc"->2;else->0});styleSpinner(this)}
        box.addView(min);box.addView(max);box.addView(stock);box.addView(label("সাজান"));box.addView(sort)
        AlertDialog.Builder(this).setTitle("পণ্য ফিল্টার").setView(box).setPositiveButton("প্রয়োগ করুন"){_,_->minPrice=min.text.toString().toDoubleOrNull()?.coerceAtLeast(0.0)?:0.0;maxPrice=max.text.toString().toDoubleOrNull()?.takeIf{it>0}?:Double.MAX_VALUE;onlyInStock=stock.isChecked;sortMode=when(sort.selectedItemPosition){1->"price_asc";2->"price_desc";else->"newest"};applyFilter()}.setNeutralButton("রিসেট"){_,_->minPrice=0.0;maxPrice=Double.MAX_VALUE;onlyInStock=false;sortMode="newest";applyFilter()}.setNegativeButton("বন্ধ",null).show()
    }
    private fun filterCategory(id:String,name:String) { categoryFilter=id; b.tvProductHeading.text=if(id=="all") "সকল পণ্য" else name; applyFilter() }

    private fun showCategoryPage() {
        fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.surface_sub))
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundColor(getColor(R.color.surface))
        }
        val back = TextView(this).apply {
            text = ""
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.text_main))
            setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_action_back, 0, 0, 0)
            contentDescription = "পেছনে যান"
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(46))
        }
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        titles.addView(TextView(this).apply {
            text = "ক্যাটালগ"
            textSize = 20f
            setTypeface(typeface, 1)
            setTextColor(getColor(R.color.text_main))
        })
        titles.addView(TextView(this).apply {
            text = "আপনার পছন্দের পণ্য খুঁজে নিন"
            textSize = 11f
            setTextColor(getColor(R.color.text_secondary))
        })
        toolbar.addView(back)
        toolbar.addView(titles)
        toolbar.addView(TextView(this).apply {
            text = cart.values.sumOf { it.qty }.toString()
            textSize = 13f
            setTextColor(getColor(R.color.gold_dark))
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_header_cart, 0, 0, 0)
            compoundDrawablePadding = dp(5)
            contentDescription = "কার্ট খুলুন"
            setOnClickListener { showCart() }
        })
        page.addView(toolbar, LinearLayout.LayoutParams(-1, -2))

        val search = EditText(this).apply {
            hint = "পণ্য, ব্র্যান্ড বা ক্যাটাগরি খুঁজুন"
            isSingleLine = true
            textSize = 14f
            setPadding(dp(14), 0, dp(14), 0)
            setTextColor(getColor(R.color.text_main))
            background = getDrawable(R.drawable.bg_form_field)
        }
        val searchBox = LinearLayout(this).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8))
            addView(search, LinearLayout.LayoutParams(-1, dp(46)))
            setBackgroundColor(getColor(R.color.surface))
        }
        // Search, category chips and filter controls are one virtualized header.
        val catalogHeader = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(searchBox, LinearLayout.LayoutParams(-1, -2))
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(10), dp(8), dp(4))
        }
        var selected = categoryFilter
        val categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val categoryScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryRow, FrameLayout.LayoutParams(-2, -2))
        }
        val count = TextView(this).apply {
            textSize = 12f
            setTextColor(getColor(R.color.text_secondary))
            setPadding(dp(4), dp(8), dp(8), dp(8))
        }
        val filter = TextView(this).apply {
            text = "ফিল্টার ও সাজান"
            textSize = 12f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(getColor(R.color.gold_dark))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = getDrawable(R.drawable.bg_form_field)
        }
        body.addView(categoryScroller, LinearLayout.LayoutParams(-1, -2))
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(count, LinearLayout.LayoutParams(0, -2, 1f))
            addView(filter, LinearLayout.LayoutParams(-2, -2))
        }
        body.addView(controls, LinearLayout.LayoutParams(-1, -2))
        catalogHeader.addView(body, LinearLayout.LayoutParams(-1, -2))

        val grid = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = if (position == 0) 2 else 1
                }
            }
            setHasFixedSize(false)
            setItemViewCacheSize(4)
            itemAnimator = null
            clipToPadding = false
            setPadding(0, 0, 0, dp(8))
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val catalogProductAdapter = ProductAdapter(
            mutableListOf(),
            { wishlist.contains(it) },
            ::showProduct,
            ::quickAdd,
            ::toggleWish,
            { toggles.optBoolean("f_p_brand", true) },
            { toggles.optBoolean("f_p_oldprice", true) },
            ::buyNow,
            { toggles.optBoolean("f_s_wishlist", true) }
        )
        grid.adapter = androidx.recyclerview.widget.ConcatAdapter(
            SingleViewAdapter(catalogHeader),
            catalogProductAdapter
        )
        page.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        var query = ""
        var rows: List<JSONObject> = emptyList()
        var catalogDisplayedCount = 0
        val catalogInitialBatchSize = 40
        val catalogBatchSize = 100
        var pendingCatalogFilter: Runnable? = null

        fun appendNextCatalogBatch() {
            if (catalogDisplayedCount >= rows.size) return
            val start = catalogDisplayedCount
            val end = minOf(start + catalogBatchSize, rows.size)
            if (end <= start) return
            catalogDisplayedCount = end
            catalogProductAdapter.append(rows.subList(start, end))
        }

        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0 || catalogDisplayedCount >= rows.size) return
                val last = (recyclerView.layoutManager as? GridLayoutManager)
                    ?.findLastVisibleItemPosition() ?: return
                // Adapter position zero belongs to the full-width header.
                if (last >= catalogDisplayedCount - 6) {
                    appendNextCatalogBatch()
                    if (catalogDisplayedCount >= rows.size && productServerHasMore) {
                        loadNextProductPage()
                    }
                }
            }
        })

        fun refresh(preservePosition: Boolean = false, preserveCount: Boolean = false) {
            val previousCount = catalogDisplayedCount
            rows = products.filter { p ->
                val catName = categories.firstOrNull {
                    it.optString("id") == p.optString("category_id")
                }?.optString("name").orEmpty()
                val hay = listOf(
                    p.optString("title"),
                    p.optString("brand"),
                    p.optString("description"),
                    catName
                ).joinToString(" ").lowercase(Locale.ROOT)
                (selected == "all" || p.optString("category_id") == selected) &&
                    (query.isBlank() || hay.contains(query.lowercase(Locale.ROOT))) &&
                    p.optDouble("price") >= minPrice &&
                    p.optDouble("price") <= maxPrice &&
                    (!onlyInStock || availableStock(p, "", "") > 0)
            }
            rows = when (sortMode) {
                "price_asc" -> rows.sortedBy { it.optDouble("price") }
                "price_desc" -> rows.sortedByDescending { it.optDouble("price") }
                else -> rows.sortedByDescending { it.optString("created_at") }
            }
            catalogDisplayedCount = minOf(
                rows.size,
                if (preserveCount) maxOf(previousCount, catalogInitialBatchSize)
                else catalogInitialBatchSize
            )
            catalogProductAdapter.replace(rows.take(catalogDisplayedCount))
            count.text = rows.size.toString() + " টি পণ্য পাওয়া গেছে"
            if (!preservePosition) grid.scrollToPosition(0)
            if (query.isNotBlank() && productServerHasMore && !productServerLoading) {
                loadNextProductPage()
            }
        }

        fun renderCategoryChips() {
            categoryRow.removeAllViews()
            val choices = listOf(
                JSONObject().put("id", "all").put("name", "সব পণ্য")
            ) + categories
            choices.forEach { cat ->
                val id = cat.optString("id")
                val active = selected == id
                val chip = TextView(this).apply {
                    text = cat.optString("name")
                    textSize = 12f
                    setTypeface(typeface, 1)
                    setTextColor(getColor(if (active) android.R.color.white else R.color.text_main))
                    setPadding(dp(15), dp(10), dp(15), dp(10))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(getColor(if (active) R.color.gold else R.color.surface))
                        cornerRadius = dp(22).toFloat()
                        if (!active) setStroke(dp(1), getColor(R.color.border))
                    }
                    setOnClickListener {
                        selected = id
                        renderCategoryChips()
                        refresh()
                    }
                }
                val lp = LinearLayout.LayoutParams(-2, -2)
                lp.marginEnd = dp(8)
                categoryRow.addView(chip, lp)
            }
        }

        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                pendingCatalogFilter?.let { searchHandler.removeCallbacks(it) }
                val task = Runnable { refresh() }
                pendingCatalogFilter = task
                searchHandler.postDelayed(task, 180L)
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        filter.setOnClickListener {
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), 0)
            }
            val min = EditText(this).apply {
                hint = "সর্বনিম্ন দাম (৳)"
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(if (minPrice > 0) minPrice.toInt().toString() else "")
                styleFormField(this)
            }
            val max = EditText(this).apply {
                hint = "সর্বোচ্চ দাম (৳)"
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(if (maxPrice < Double.MAX_VALUE) maxPrice.toInt().toString() else "")
                styleFormField(this)
            }
            val stock = CheckBox(this).apply {
                text = "শুধু স্টকে থাকা পণ্য"
                isChecked = onlyInStock
            }
            val sort = Spinner(this).apply {
                adapter = spinnerAdapter(listOf("নতুন আগে", "দাম কম থেকে বেশি", "দাম বেশি থেকে কম"))
                setSelection(when (sortMode) {
                    "price_asc" -> 1
                    "price_desc" -> 2
                    else -> 0
                })
                styleSpinner(this)
            }
            panel.addView(min)
            panel.addView(max)
            panel.addView(stock)
            panel.addView(label("পণ্য সাজান"))
            panel.addView(sort)
            AlertDialog.Builder(this)
                .setTitle("ফিল্টার ও সাজান")
                .setView(panel)
                .setPositiveButton("প্রয়োগ করুন") { _, _ ->
                    minPrice = min.text.toString().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    maxPrice = max.text.toString().toDoubleOrNull()?.takeIf { it > 0 } ?: Double.MAX_VALUE
                    onlyInStock = stock.isChecked
                    sortMode = when (sort.selectedItemPosition) {
                        1 -> "price_asc"
                        2 -> "price_desc"
                        else -> "newest"
                    }
                    refresh()
                }
                .setNeutralButton("রিসেট") { _, _ ->
                    minPrice = 0.0
                    maxPrice = Double.MAX_VALUE
                    onlyInStock = false
                    sortMode = "newest"
                    refresh()
                }
                .setNegativeButton("বন্ধ", null)
                .show()
        }

        renderCategoryChips()
        refresh()
        catalogDataChanged = { refresh(preservePosition = true, preserveCount = true) }
        back.setOnClickListener {
            pendingCatalogFilter?.let { searchHandler.removeCallbacks(it) }
            catalogDataChanged = null
            showHomeTab()
        }
        showMainScreen(page, "catalog")
        activePageBack = {
            pendingCatalogFilter?.let { searchHandler.removeCallbacks(it) }
            catalogDataChanged = null
            showHomeTab()
        }
    }
    private fun hasVariantStock(p:JSONObject)=p.optJSONObject("variant_stock")!=null
    private fun availableStock(p:JSONObject,size:String,color:String):Int {
        val total=p.optInt("stock",0).coerceAtLeast(0)
        val vs=p.optJSONObject("variant_stock") ?: return total
        if (vs.length() == 0) return total
        if (size.isBlank() && color.isBlank()) {
            var available = 0
            val keys = vs.keys()
            while (keys.hasNext()) available += vs.optInt(keys.next(), 0).coerceAtLeast(0)
            return available
        }
        listOf("$size|$color","$size|","|$color","|").forEach { key ->
            if (vs.has(key)) return vs.optInt(key,0).coerceAtLeast(0)
        }
        return 0
    }
    private fun addLine(p:JSONObject,size:String,color:String,qty:Int=1) {
        if (settings.optBoolean("maintenance", false)) { toast("দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে"); return }
        val configuredVariants = p.optJSONObject("variant_stock")
        if (configuredVariants != null && configuredVariants.length() > 0 &&
            size.isBlank() && color.isBlank() && !configuredVariants.has("|")) {
            toast("এই পণ্যটি কিনতে আগে সাইজ বা রঙ নির্বাচন করুন")
            return
        }
        val left=availableStock(p,size,color); val key=cartKey(p.optString("id"),size,color); val old=cart[key]?.qty ?: 0
        if(left<=old) { toast("এই ভ্যারিয়েন্টের পর্যাপ্ত স্টক নেই"); return }
        val line=cart[key]; if(line==null) cart[key]=CartLine(p,qty,size,color) else line.qty=(line.qty+qty).coerceAtMost(left)
        saveLocal(); toast("কার্টে যোগ হয়েছে")
    }
    private fun quickAdd(p:JSONObject) {
        val size = if (toggles.optBoolean("f_p_size", true)) stringArray(p.optJSONArray("sizes")).firstOrNull().orEmpty() else ""
        val color = if (toggles.optBoolean("f_p_color", true)) stringArray(p.optJSONArray("colors")).firstOrNull().orEmpty() else ""
        addLine(p, size, color)
    }
    private fun buyNow(p: JSONObject) {
        if (settings.optBoolean("maintenance", false)) { toast("দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে"); return }
        val size = if (toggles.optBoolean("f_p_size", true)) stringArray(p.optJSONArray("sizes")).firstOrNull().orEmpty() else ""
        val color = if (toggles.optBoolean("f_p_color", true)) stringArray(p.optJSONArray("colors")).firstOrNull().orEmpty() else ""
        val key = cartKey(p.optString("id"), size, color)
        val before = cart[key]?.qty ?: 0
        addLine(p, size, color)
        if ((cart[key]?.qty ?: 0) > before) showCheckout()
    }
    private fun toggleWish(p:JSONObject) { if(!toggles.optBoolean("f_s_wishlist",true)){toast("পছন্দের তালিকা Admin থেকে বন্ধ রাখা হয়েছে");return}; val id=p.optString("id"); if(!wishlist.add(id)) wishlist.remove(id); saveLocal(); toast(if(wishlist.contains(id)) "পছন্দের তালিকায় যোগ হয়েছে" else "পছন্দের তালিকা থেকে সরানো হয়েছে") }
    private fun showWishlist() {
        if (!toggles.optBoolean("f_s_wishlist", true)) { toast("পছন্দের তালিকা Admin থেকে বন্ধ রাখা হয়েছে"); return }
        val density = resources.displayMetrics.density
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding((10*density).toInt(), (12*density).toInt(), (10*density).toInt(), (18*density).toInt()) }
        val rows = products.filter { wishlist.contains(it.optString("id")) }
        val summary = TextView(this).apply { text = "${rows.size} টি সংরক্ষিত পণ্য"; textSize = 12f; setTextColor(getColor(R.color.text_secondary)); setPadding((6*density).toInt(), 0, 0, (10*density).toInt()) }
        content.addView(summary)
        if (rows.isEmpty()) content.addView(TextView(this).apply { text = "আপনার পছন্দের তালিকা খালি\\nপছন্দের পণ্যে হৃদয় আইকন চাপলে এখানে পাওয়া যাবে।"; gravity = Gravity.CENTER; textSize = 14f; setTextColor(getColor(R.color.text_secondary)); setPadding(20, 48, 20, 48) })
        else {
            val grid = WrapContentRecyclerView(this).apply { layoutManager = GridLayoutManager(this@MainActivity, 2); isNestedScrollingEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER }
            val adapter = ProductAdapter(rows.toMutableList(), { wishlist.contains(it) }, ::showProduct, ::quickAdd, ::toggleWish, { toggles.optBoolean("f_p_brand", true) }, { toggles.optBoolean("f_p_oldprice", true) }, ::buyNow, { toggles.optBoolean("f_s_wishlist", true) })
            grid.adapter = adapter
            content.addView(grid, LinearLayout.LayoutParams(-1, -2))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        createMainPage("পছন্দের তালিকা", scroll, "wishlist")
    }

    private fun showProduct(p:JSONObject) {
        val recent = runCatching { JSONArray(prefs.getString("recent_products", "[]")) }.getOrElse { JSONArray() }
        val ids = (0 until recent.length()).map { recent.optString(it) }.filter { it != p.optString("id") }.toMutableList(); ids.add(0, p.optString("id")); val saved = JSONArray(); ids.take(10).forEach { saved.put(it) }; prefs.edit().putString("recent_products", saved.toString()).apply(); renderRecentlyViewed()
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,14,20,12) }
        val galleryUrls = (listOf(p.optString("image_url")) + stringArray(p.optJSONArray("image_gallery")) + stringArray(p.optJSONArray("imageGallery"))).filter { it.isNotBlank() }.distinct()
        var selectedImage = galleryUrls.firstOrNull().orEmpty()
        val image=ImageView(this).apply {
            layoutParams=LinearLayout.LayoutParams(-1,220)
            scaleType=ImageView.ScaleType.FIT_CENTER
            contentDescription = "পণ্যের ছবি"
            setBackgroundColor(getColor(R.color.image_placeholder))
            load(selectedImage)
            setOnClickListener { showImageZoom(selectedImage, galleryUrls) }
        }
        val galleryStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        galleryUrls.forEach { url -> val thumb = ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(68,68).apply { setMargins(4,8,4,8) }
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "পণ্যের ছবির থাম্বনেইল"
            background = getDrawable(R.drawable.bg_card_ripple)
            load(url)
            setOnClickListener { selectedImage = url; image.load(url); } }; galleryStrip.addView(thumb) }
        val title=TextView(this).apply { text=p.optString("title"); textSize=20f; setTypeface(null, android.graphics.Typeface.BOLD); setTextColor(getColor(R.color.text_main)); setPadding(0,14,0,6) }
        val price=TextView(this).apply { text="৳ ${money(p.optDouble("price"))}"; textSize=22f; setTypeface(null, android.graphics.Typeface.BOLD); setTextColor(getColor(R.color.gold_dark)) }
        val desc=TextView(this).apply {
            text=p.optString("description","বিবরণ নেই")
            textSize=14f
            setTextColor(getColor(R.color.text_secondary))
            setPadding(0,10,0,12)
            setLineSpacing(3f, 1f)
        }
        box.addView(image); if (galleryUrls.size > 1) box.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(galleryStrip) }); box.addView(title); box.addView(price)
        val share = Button(this).apply { text = "পণ্য শেয়ার করুন"; styleActionButton(this, false); setOnClickListener { shareProduct(p) } }; box.addView(share)
        val sizes=stringArray(p.optJSONArray("sizes")); val colors=stringArray(p.optJSONArray("colors"))
        val sizeSpin=Spinner(this); val colorSpin=Spinner(this); styleSpinner(sizeSpin); styleSpinner(colorSpin)
        if(sizes.isNotEmpty() && toggles.optBoolean("f_p_size",true)) { box.addView(label("সাইজ নির্বাচন করুন")); sizeSpin.adapter=spinnerAdapter(sizes); box.addView(sizeSpin) }
        if(colors.isNotEmpty() && toggles.optBoolean("f_p_color",true)) { box.addView(label("কালার নির্বাচন করুন")); colorSpin.adapter=spinnerAdapter(colors); box.addView(colorSpin) }
        val stock=TextView(this).apply {
            setPadding(12,9,12,9)
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = getDrawable(R.drawable.bg_card)
        }; box.addView(stock)
        fun refreshStock() { val sz=if(sizeSpin.parent!=null && sizes.isNotEmpty() && toggles.optBoolean("f_p_size",true)) sizeSpin.selectedItem?.toString().orEmpty() else ""; val co=if(colorSpin.parent!=null && colors.isNotEmpty() && toggles.optBoolean("f_p_color",true)) colorSpin.selectedItem?.toString().orEmpty() else ""; val n=availableStock(p,sz,co); stock.text=if(n>0) "এই ভ্যারিয়েন্টে স্টক: $n" else "এই ভ্যারিয়েন্টের স্টক শেষ"; stock.setTextColor(getColor(if(n>0) R.color.success else R.color.danger)) }
        sizeSpin.onItemSelectedListener=spinnerListener { refreshStock() }; colorSpin.onItemSelectedListener=spinnerListener { refreshStock() }; refreshStock(); box.addView(desc)
        val reviews=TextView(this).apply { text="রিভিউ লোড হচ্ছে…"; setPadding(0,8,0,4); textSize=13f }
        box.addView(reviews)
        activeReviewView = reviews
        activeReviewProductId = p.optString("id")
        loadProductReviews(p.optString("id"), reviews)
        val returnTab = activeMainTab
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(box) }
        val pageContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pageContent.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(12, 8, 12, 12) }
        val addToCart = Button(this).apply { text = "কার্টে যোগ করুন"; styleActionButton(this, false); textSize = 11f; setPadding(dpForMainPage(5), dpForMainPage(6), dpForMainPage(5), dpForMainPage(6)); isSingleLine = true; minWidth = 0 }
        val buyNow = Button(this).apply { text = "এখনই কিনুন"; styleActionButton(this, true); textSize = 11f; setPadding(dpForMainPage(5), dpForMainPage(6), dpForMainPage(5), dpForMainPage(6)); isSingleLine = true; minWidth = 0 }
        actions.addView(addToCart, LinearLayout.LayoutParams(0, dpForMainPage(50), 1f).apply { setMargins(3, 0, 5, 0) })
        actions.addView(buyNow, LinearLayout.LayoutParams(0, dpForMainPage(50), 1f).apply { setMargins(5, 0, 3, 0) })
        pageContent.addView(actions)
        fun selectedVariant(): Pair<String, String> {
            val size = if (sizes.isNotEmpty() && toggles.optBoolean("f_p_size", true)) sizeSpin.selectedItem?.toString().orEmpty() else ""
            val color = if (colors.isNotEmpty() && toggles.optBoolean("f_p_color", true)) colorSpin.selectedItem?.toString().orEmpty() else ""
            return size to color
        }
        addToCart.setOnClickListener {
            val (size, color) = selectedVariant()
            addLine(p, size, color)
        }
        buyNow.setOnClickListener {
            val (size, color) = selectedVariant()
            val before = cart[cartKey(p.optString("id"), size, color)]?.qty ?: 0
            addLine(p, size, color)
            if ((cart[cartKey(p.optString("id"), size, color)]?.qty ?: 0) > before) showCheckout()
        }
        val reviewButton = Button(this).apply { text = "রিভিউ লিখুন"; styleActionButton(this, false); setOnClickListener { openReview(p) } }
        box.addView(reviewButton)
        createMainPage("পণ্যের বিবরণ", pageContent, returnTab) {
            if (activeReviewView === reviews) { activeReviewView = null; activeReviewProductId = null }
            when (returnTab) { "catalog" -> showCategoryPage(); "cart" -> showCart(); "wishlist" -> showWishlist(); "profile" -> showProfile(); else -> showHomeTab() }
        }
    }

    private fun shareProduct(p: JSONObject) {
        val text = "${p.optString("title")}\nমূল্য: ৳${money(p.optDouble("price"))}\n${p.optString("description")}\nhttps://mm-bazaar.web.app/?p=${Uri.encode(p.optString("id"))}"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "পণ্য শেয়ার করুন"))
    }

    private fun showCart() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16,8,16,8) }
        val rowsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        var checkoutButton: Button? = null
        fun updateCheckoutAvailability() {
            val minimum = settings.optDouble("min_order", 0.0)
            checkoutButton?.apply {
                isEnabled = cart.isEmpty() || subtotal() >= minimum
                text = when {
                    cart.isEmpty() -> "শপিং করুন"
                    isEnabled -> "চেকআউট"
                    else -> "ন্যূনতম ৳${money(minimum)} অর্ডার করুন"
                }
            }
        }
        fun redraw() {
            rowsContainer.removeAllViews()
            if (cart.isEmpty()) {
                rowsContainer.addView(TextView(this).apply {
                    text = "আপনার কার্ট খালি। পছন্দের পণ্য খুঁজে শপিং শুরু করুন।"
                    gravity = Gravity.CENTER
                    setPadding(18, 28, 18, 28)
                    setTextColor(getColor(R.color.text_secondary))
                })
            }
            cart.values.toList().forEach { line ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(10,10,10,10)
                    background = getDrawable(R.drawable.bg_card_ripple)
                    contentDescription = "কার্টের পণ্য: ${line.product.optString("title")}"
                }
                val image = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(76,76).apply { setMargins(4,4,4,4) }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = "কার্ট পণ্যের ছবি"
                    setBackgroundColor(getColor(R.color.image_placeholder))
                    load(line.product.optString("image_url"))
                }
                val info = TextView(this).apply { text = "${line.product.optString("title")}\n${if(line.size.isNotBlank()) "সাইজ: ${line.size}  " else ""}${if(line.color.isNotBlank()) "কালার: ${line.color}" else ""}\n৳${money(line.product.optDouble("price")*line.qty)}"; layoutParams = LinearLayout.LayoutParams(0,-2,1f); setPadding(8,0,4,0); setTextColor(getColor(R.color.text_main)); textSize = 13f; setLineSpacing(2f, 1f) }
                val controls = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; minimumWidth=(44*resources.displayMetrics.density).toInt() }
                val plus = Button(this).apply { text=""; minWidth=40; styleActionButton(this, false); setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_qty_plus,0,0,0); setOnClickListener { if(line.qty<availableStock(line.product,line.size,line.color)){line.qty++;saveLocal();redraw()}else toast("স্টক সীমা অতিক্রম করা যাবে না") } }
                val count = TextView(this).apply { text=line.qty.toString(); gravity=Gravity.CENTER; setTextColor(getColor(R.color.text_main)); setPadding(4,2,4,2) }
                val minus = Button(this).apply { text=""; minWidth=40; styleActionButton(this, false); setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_qty_minus,0,0,0); setOnClickListener { line.qty--; if(line.qty<=0)cart.remove(cartKey(line.product.optString("id"),line.size,line.color));saveLocal();redraw() } }
                controls.addView(plus); controls.addView(count); controls.addView(minus)
                val del = ImageView(this).apply { setImageResource(R.drawable.ic_cart_remove); contentDescription = "কার্ট থেকে পণ্য সরান"; setPadding(8,8,8,8); setOnClickListener { cart.remove(cartKey(line.product.optString("id"),line.size,line.color)); saveLocal(); redraw() } }
                row.addView(image); row.addView(info); row.addView(controls); row.addView(del)
                var downX = 0f; var downY = 0f
                info.setOnTouchListener { _, event -> when(event.action) {
                    MotionEvent.ACTION_DOWN -> { downX=event.rawX; downY=event.rawY; true }
                    MotionEvent.ACTION_UP -> {
                        val dx=event.rawX-downX; val dy=event.rawY-downY
                        if(dx < -85 && kotlin.math.abs(dx)>kotlin.math.abs(dy)) {
                            val key = cartKey(line.product.optString("id"),line.size,line.color)
                            val removed = cart.remove(key)
                            saveLocal(); redraw()
                            Snackbar.make(box, "পণ্যটি সরানো হয়েছে", Snackbar.LENGTH_LONG)
                                .setAction("আনডু") { if (removed != null) { cart[key] = removed; saveLocal(); redraw() } }
                                .show()
                        }
                        true
                    }
                    else -> true
                } }
                rowsContainer.addView(row); rowsContainer.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(-1,8) })
            }
            updateCheckoutAvailability()
        }
        box.addView(rowsContainer)
        val couponInput = EditText(this).apply { hint = "কুপন কোড"; setSingleLine(true); inputType = InputType.TYPE_CLASS_TEXT; setText(appliedCoupon); styleFormField(this) }
        val couponStatus = TextView(this).apply { setPadding(0,4,0,8); setTextColor(getColor(R.color.success)) }
        val discountBadge = TextView(this).apply { text="কুপন ছাড়"; setPadding(12,7,12,7); setTextColor(getColor(R.color.success)); background=getDrawable(R.drawable.bg_card); visibility=View.GONE }
        val couponRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val apply = Button(this).apply { text = if(appliedCoupon.isBlank()) "কুপন প্রয়োগ" else "কুপন আপডেট"; styleActionButton(this, true) }
        val remove = Button(this).apply { text = "বাদ দিন"; styleActionButton(this, false); visibility = if(appliedCoupon.isBlank()) View.GONE else View.VISIBLE }
        couponRow.addView(couponInput, LinearLayout.LayoutParams(0,-2,1f)); couponRow.addView(apply); couponRow.addView(remove)
        box.addView(label("কুপন / ডিসকাউন্ট")); box.addView(couponRow); box.addView(couponStatus); box.addView(discountBadge)
        val zone = Spinner(this).apply { adapter = spinnerAdapter(listOf("ঢাকার ভিতরে", "ঢাকার বাইরে")); setSelection(if(currentZone=="in")0 else 1); styleSpinner(this) }
        box.addView(label("ডেলিভারি এলাকা")); box.addView(zone)
        val summary = TextView(this).apply { setPadding(0,10,0,8); setTextColor(getColor(R.color.text_main)); textSize=13f }
        val progress = ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100 }
        val progressText = TextView(this).apply { setPadding(0,4,0,8); setTextColor(getColor(R.color.gold_dark)); textSize=12f }
        box.addView(summary); box.addView(progress); box.addView(progressText)
        fun updateSummary() {
            currentZone = if(zone.selectedItemPosition==0) "in" else "out"
            val sub = subtotal(); val discount = discountPreview.coerceIn(0.0,sub); val after = (sub-discount).coerceAtLeast(0.0)
            val threshold = settings.optDouble("free_delivery_threshold",0.0); val free = threshold>0 && after>=threshold
            val delivery = if(free) 0.0 else settings.optDouble(if(currentZone=="in")"del_in" else "del_out",if(currentZone=="in")60.0 else 120.0)
            val tax = (after*settings.optDouble("tax",0.0)/100.0).roundToInt().toDouble()
            summary.text = "পণ্যমূল্য: ৳${money(sub)}\nছাড়: -৳${money(discount)}\nডেলিভারি: ${if(free)"ফ্রি" else "৳${money(delivery)}"}\nট্যাক্স: ৳${money(tax)}\nসর্বমোট: ৳${money(after+delivery+tax)}"
            if(threshold>0){ progress.visibility=View.VISIBLE; progress.progress=((after/threshold)*100).toInt().coerceIn(0,100); progressText.text=if(free)"ফ্রি ডেলিভারি পেয়েছেন" else "আর ৳${money(threshold-after)} যোগ করলে ফ্রি ডেলিভারি" } else { progress.visibility=View.GONE; progressText.text="" }
            couponStatus.text = if(appliedCoupon.isNotBlank()) "✓ $appliedCoupon কুপন প্রয়োগ হয়েছে" else ""
            discountBadge.text = "ডিসকাউন্ট  −৳${money(discount)}"
            discountBadge.visibility = if(discount>0) View.VISIBLE else View.GONE
            remove.visibility=if(appliedCoupon.isBlank())View.GONE else View.VISIBLE
        }
        zone.onItemSelectedListener=spinnerListener{updateSummary()}
        apply.setOnClickListener {
            val code=couponInput.text.toString().trim().uppercase(); if(code.isBlank()){toast("কুপন কোড লিখুন");return@setOnClickListener}
            lifecycleScope.launch { runCatching {
                val a=api.select("coupons","select=*&code=eq.${Uri.encode(code)}&is_active=eq.true"); if(a.length()==0)throw IllegalArgumentException("অবৈধ কুপন কোড")
                val c=a.getJSONObject(0); val expiry=c.optString("expires_at")
                if(expiry.isNotBlank() && (parseIsoMillis(expiry)?.let{it<System.currentTimeMillis()} ?: (expiry.take(19)<SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.US).format(Date()))))throw IllegalArgumentException("কুপনের মেয়াদ শেষ")
                val usageLimit=c.optInt("usage_limit",0); if(usageLimit>0 && usageLimit<=c.optInt("used_count",0))throw IllegalArgumentException("কুপনের ব্যবহার সীমা শেষ")
                if(subtotal()<c.optDouble("min_order",0.0))throw IllegalArgumentException("ন্যূনতম অর্ডার ৳${money(c.optDouble("min_order"))}")
                discountPreview=couponDiscount(code,subtotal(),c); appliedCoupon=code; updateSummary(); toast("কুপন প্রয়োগ হয়েছে")
            }.onFailure { discountPreview=0.0; appliedCoupon=""; updateSummary(); toast(it.message?:"কুপন যাচাই ব্যর্থ") } }
        }
        remove.setOnClickListener { appliedCoupon=""; discountPreview=0.0; couponInput.text.clear(); updateSummary(); toast("কুপন সরানো হয়েছে") }
        redraw(); updateSummary()
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(getColor(R.color.surface_sub)) }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        scroll.addView(box)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        checkoutButton = Button(this).apply {
            text = "চেকআউট"
            styleActionButton(this, true)
            setOnClickListener {
                if (cart.isEmpty()) showHomeTab()
                else if (subtotal() >= settings.optDouble("min_order", 0.0)) showCheckout()
            }
        }
        page.addView(checkoutButton, LinearLayout.LayoutParams(-1, dpForMainPage(52)).apply { setMargins(dpForMainPage(16), dpForMainPage(8), dpForMainPage(16), dpForMainPage(12)) })
        updateCheckoutAvailability()
        createMainPage("আপনার কার্ট (${cart.values.sumOf { it.qty }})", page, "cart")
    }
    private fun dpForMainPage(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun subtotal()=cart.values.sumOf{it.product.optDouble("price")*it.qty}
    private fun couponDiscount(code:String, sub:Double, c:JSONObject):Double { var d=if(c.optString("type")=="percent") (sub*c.optDouble("value")/100.0).roundToInt().toDouble() else c.optDouble("value"); if(c.has("max_discount")&&!c.isNull("max_discount")) d=minOf(d,c.optDouble("max_discount")); return d.coerceIn(0.0,sub) }
    private fun totals():Triple<Double,Double,Double> { val sub=subtotal(); val discount=if(appliedCoupon.isBlank())0.0 else discountPreview; val after=(sub-discount).coerceAtLeast(0.0); val free=settings.optDouble("free_delivery_threshold",0.0)>0&&after>=settings.optDouble("free_delivery_threshold",0.0); val delivery=if(free)0.0 else settings.optDouble(if(currentZone=="in")"del_in" else "del_out",if(currentZone=="in")60.0 else 120.0); val tax=(after*settings.optDouble("tax",0.0)/100.0).roundToInt().toDouble(); return Triple(delivery,tax,after+delivery+tax) }

    private fun showCheckout() {
        if (settings.optBoolean("maintenance", false)) { toast("দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে"); return }
        if(cart.isEmpty())return
        if(!toggles.optBoolean("f_s_guest_checkout",true)&&api.userId==null){showAuth();return}
        val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,12,20,12)}
        fun field(h:String,type:Int=InputType.TYPE_CLASS_TEXT):EditText=EditText(this).apply {
            hint=h
            inputType=type
            styleFormField(this)
            form.addView(this, LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,5,0,9) })
        }
        val name=field("আপনার নাম");val phone=field("মোবাইল নম্বর (01XXXXXXXXX)",InputType.TYPE_CLASS_PHONE).apply{filters=arrayOf(android.text.InputFilter.LengthFilter(11))};val address=field("সম্পূর্ণ ঠিকানা").apply{minLines=2;gravity=Gravity.TOP};val notes=field("অর্ডার নোট (ঐচ্ছিক)").apply{minLines=2;gravity=Gravity.TOP};val coupon=field("কুপন কোড (ঐচ্ছিক)").apply{setText(appliedCoupon);filters=arrayOf(android.text.InputFilter.AllCaps())}
        val applyCouponButton=Button(this).apply{text="কুপন প্রয়োগ করুন";styleActionButton(this,false)};form.addView(applyCouponButton)
        if(api.userId!=null){name.setText(userData.optString("name"));phone.setText(userData.optString("phone"));address.setText(userData.optString("address"))}
        val zone=Spinner(this);zone.adapter=spinnerAdapter(listOf("ঢাকার ভিতরে","ঢাকার বাইরে"));styleSpinner(zone);form.addView(label("ডেলিভারি এলাকা"));form.addView(zone)
        val payMethods = mutableListOf<Pair<String, String>>()
        if (settings.optBoolean("cod_on", true)) payMethods.add("cod" to "ক্যাশ অন ডেলিভারি")
        if (settings.optBoolean("bkash_on", true) && settings.optString("bkash").isNotBlank()) payMethods.add("bkash" to "বিকাশ")
        if (settings.optBoolean("nagad_on", true) && settings.optString("nagad").isNotBlank()) payMethods.add("nagad" to "নগদ")
        if (payMethods.isEmpty()) { toast("Admin থেকে কোনো বৈধ পেমেন্ট পদ্ধতি চালু নেই"); return }
        val pay=Spinner(this);pay.adapter=spinnerAdapter(payMethods.map{it.second});styleSpinner(pay);form.addView(label("পেমেন্ট পদ্ধতি"));form.addView(pay)
        val paymentNumber = TextView(this).apply {
            setPadding(12, 10, 12, 10)
            setTextColor(getColor(R.color.text_main))
            background = getDrawable(R.drawable.bg_card)
            visibility = View.GONE
        }
        val copyPaymentNumber = Button(this).apply { text = "পেমেন্ট নম্বর কপি করুন"; styleActionButton(this, false); visibility = View.GONE }
        form.addView(paymentNumber); form.addView(copyPaymentNumber)
        val trx=field("বিকাশ/নগদ TrxID (অনলাইন পেমেন্টে)")
        val summary=TextView(this).apply {
            setPadding(14,12,14,12)
            setTextColor(getColor(R.color.gold_dark))
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = getDrawable(R.drawable.bg_card)
        };form.addView(summary)
        val waAvailable=toggles.optBoolean("f_s_wa_checkout",true)&&settings.optString("whatsapp",settings.optString("phone")).filter{it.isDigit()}.length>=10
        if(waAvailable)form.addView(TextView(this).apply{text="WhatsApp-এ অর্ডার পাঠানো যাবে";setTextColor(getColor(R.color.success));setPadding(0,4,0,4)})
        fun updateSummary(){
            currentZone=if(zone.selectedItemPosition==0)"in" else "out"
            selectedPayment=payMethods[pay.selectedItemPosition.coerceIn(0,payMethods.lastIndex)].first
            val after=(subtotal()-discountPreview).coerceAtLeast(0.0)
            val free=settings.optDouble("free_delivery_threshold",0.0)>0&&after>=settings.optDouble("free_delivery_threshold",0.0)
            val delivery=if(free)0.0 else settings.optDouble(if(currentZone=="in")"del_in" else "del_out",if(currentZone=="in")60.0 else 120.0)
            val tax=(after*settings.optDouble("tax",0.0)/100.0).roundToInt().toDouble()
            val total=after+delivery+tax
            val number=when(selectedPayment){"bkash"->settings.optString("bkash");"nagad"->settings.optString("nagad");else->""}
            paymentNumber.visibility=if(number.isNotBlank())View.VISIBLE else View.GONE
            copyPaymentNumber.visibility=if(number.isNotBlank())View.VISIBLE else View.GONE
            trx.visibility=if(selectedPayment=="cod")View.GONE else View.VISIBLE
            paymentNumber.text=if(number.isNotBlank())"${if(selectedPayment=="bkash")"বিকাশ" else "নগদ"} নম্বর: $number" else ""
            summary.text="সাবটোটাল: ৳${money(subtotal())}\nকুপন ছাড়: -৳${money(discountPreview)}\nডেলিভারি: ৳${money(delivery)}\nট্যাক্স: ৳${money(tax)}\nসর্বমোট: ৳${money(total)}"
        }
        copyPaymentNumber.setOnClickListener {
            val number=if(selectedPayment=="bkash")settings.optString("bkash") else settings.optString("nagad")
            if(number.isNotBlank()){
                val clipboard=getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Payment number",number))
                toast("পেমেন্ট নম্বর কপি হয়েছে")
            }
        }
        zone.onItemSelectedListener=spinnerListener{updateSummary()};pay.onItemSelectedListener=spinnerListener{updateSummary()};applyCouponButton.setOnClickListener{val code=coupon.text.toString().trim().uppercase();if(code.isBlank()){toast("কুপন কোড লিখুন")}else lifecycleScope.launch{runCatching{val a=api.select("coupons","select=*&code=eq.${Uri.encode(code)}&is_active=eq.true");if(a.length()==0)throw IllegalArgumentException("অবৈধ কুপন কোড");val c=a.getJSONObject(0);if(c.optString("expires_at").isNotBlank()&&(parseIsoMillis(c.optString("expires_at"))?.let{it<System.currentTimeMillis()} ?: (c.optString("expires_at").take(19)<SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.US).format(Date()))))throw IllegalArgumentException("কুপনের মেয়াদ শেষ");val usageLimit=c.optInt("usage_limit",0);if(usageLimit>0&&usageLimit<=c.optInt("used_count",0))throw IllegalArgumentException("কুপনের ব্যবহার সীমা শেষ");if(subtotal()<c.optDouble("min_order",0.0))throw IllegalArgumentException("ন্যূনতম অর্ডার ৳${money(c.optDouble("min_order"))}");discountPreview=couponDiscount(code,subtotal(),c);appliedCoupon=code;updateSummary();toast("কুপন প্রয়োগ হয়েছে")} .onFailure{discountPreview=0.0;appliedCoupon="";updateSummary();toast(it.message?:"কুপন যাচাই ব্যর্থ")}}};updateSummary()
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(form) }
        val pageContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pageContent.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(12, 8, 12, 12) }
        val confirm = Button(this).apply { text = "অর্ডার নিশ্চিত করুন"; styleActionButton(this, true) }
        actions.addView(confirm, LinearLayout.LayoutParams(0, dpForMainPage(52), 1f).apply { setMargins(3, 0, 3, 0) })
        val whatsapp = if (waAvailable) Button(this).apply { text = "WhatsApp"; styleActionButton(this, false) } else null
        whatsapp?.let { actions.addView(it, LinearLayout.LayoutParams(0, dpForMainPage(52), 1f).apply { setMargins(3, 0, 3, 0) }) }
        pageContent.addView(actions)
        confirm.setOnClickListener {
            val nm=name.text.toString().trim(); val ph=phone.text.toString().filter{it.isDigit()}; val ad=address.text.toString().trim()
            if(nm.isBlank()||!Regex("^01[3-9][0-9]{8}$").matches(ph)||ad.isBlank()){toast("নাম, সঠিক ১১ ডিজিটের নম্বর ও ঠিকানা দিন");return@setOnClickListener}
            if(selectedPayment!="cod"&&toggles.optBoolean("f_s_trx_required",true)&&trx.text.isNullOrBlank()){toast("TrxID দিন");return@setOnClickListener}
            lifecycleScope.launch { placeOrder(nm,ph,ad,notes.text.toString(),currentZone,selectedPayment,trx.text.toString(),coupon.text.toString().trim().uppercase(),confirm) }
        }
        whatsapp?.setOnClickListener {
            val nm=name.text.toString().trim(); val ph=phone.text.toString().filter{it.isDigit()}; val ad=address.text.toString().trim()
            if(nm.isBlank()||!Regex("^01[3-9][0-9]{8}$").matches(ph)||ad.isBlank()){toast("নাম, সঠিক ফোন ও ঠিকানা দিন");return@setOnClickListener}
            openWhatsApp(nm,ph,ad,notes.text.toString())
        }
        createMainPage("অর্ডার নিশ্চিত করুন", pageContent, "checkout") { showCart() }
    }

    private suspend fun placeOrder(name:String,phone:String,address:String,notes:String,zone:String,method:String,trx:String,couponCode:String,submitButton:Button) {
        if (isOrderSubmitting) return
        isOrderSubmitting = true
        submitButton.isEnabled = false
        submitButton.text = "অর্ডার হচ্ছে…" 
        try {
            if (settings.optBoolean("maintenance", false)) { toast("দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে"); return }
            if (!toggles.optBoolean("f_s_guest_checkout", true) && api.userId == null) { toast("অর্ডার করতে আগে লগইন করুন"); return }
            if (api.userId != null && userData.optBoolean("is_blocked", false)) { toast("আপনার অ্যাকাউন্ট ব্লক করা হয়েছে"); return }
            if (method == "cod" && !settings.optBoolean("cod_on", true)) { toast("ক্যাশ অন ডেলিভারি বন্ধ আছে"); return }
            if (method == "bkash" && (!settings.optBoolean("bkash_on", true) || settings.optString("bkash").isBlank())) { toast("বিকাশ পেমেন্ট বর্তমানে চালু নেই"); return }
            if (method == "nagad" && (!settings.optBoolean("nagad_on", true) || settings.optString("nagad").isBlank())) { toast("নগদ পেমেন্ট বর্তমানে চালু নেই"); return }
            val sub=subtotal();var discount=0.0
            if(couponCode.isNotBlank()){val cs=api.select("coupons","select=*&code=eq.${Uri.encode(couponCode)}&is_active=eq.true");if(cs.length()==0){toast("কুপন সঠিক নয় বা বন্ধ");return};val c=cs.getJSONObject(0);if(sub<c.optDouble("min_order",0.0)){toast("এই কুপনের ন্যূনতম অর্ডার ৳${money(c.optDouble("min_order"))}");return};val usageLimit=c.optInt("usage_limit",0);if(usageLimit>0&&usageLimit<=c.optInt("used_count",0)){toast("কুপনের ব্যবহার সীমা শেষ");return};val exp=c.optString("expires_at");if(exp.isNotBlank()&&(parseIsoMillis(exp)?.let{it<System.currentTimeMillis()} ?: (exp.take(19)<SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.US).format(Date())))){toast("কুপনের মেয়াদ শেষ");return};discount=couponDiscount(couponCode,sub,c)}
            val after=(sub-discount).coerceAtLeast(0.0);val free=settings.optDouble("free_delivery_threshold",0.0)>0&&after>=settings.optDouble("free_delivery_threshold",0.0);val del=if(free)0.0 else settings.optDouble(if(zone=="in")"del_in" else "del_out",if(zone=="in")60.0 else 120.0);val tax=(after*settings.optDouble("tax",0.0)/100.0).roundToInt().toDouble();val total=after+del+tax
            if(total<settings.optDouble("min_order",0.0)){toast("ন্যূনতম অর্ডার ৳${money(settings.optDouble("min_order"))}");return}
            val items=JSONArray();cart.values.forEach{items.put(JSONObject().put("id",it.product.optString("id")).put("qty",it.qty).put("selectedSize",it.size).put("selectedColor",it.color))}
            val payload=JSONObject().put("p_customer_name",name).put("p_phone",phone).put("p_address",address).put("p_notes",notes).put("p_delivery_zone",zone).put("p_delivery_charge",del).put("p_tax",tax).put("p_payment_method",method).put("p_trx_id",trx).put("p_coupon_code",couponCode).put("p_items",items)
            val result=api.rpc("place_order_with_guest_token",payload);val response=JSONObject(result);val orderId=response.optString("order_id");val accessToken=response.optString("access_token")
            if (api.userId == null && orderId.isNotBlank()) {
                if (accessToken.isNotBlank()) guestOrderTokens[orderId] = accessToken
                guestOrderIds.remove(orderId)
                guestOrderIds.add(0, orderId)
                while (guestOrderIds.size > 15) { val removed = guestOrderIds.removeAt(guestOrderIds.lastIndex); guestOrderTokens.remove(removed) }
            }
            cart.clear();appliedCoupon="";discountPreview=0.0;saveLocal();if(api.userId!=null)refreshUserData()
            showOrderSuccess(orderId)
        }catch(e:Exception){toast("অর্ডার করা যায়নি: ${e.message}")} finally {
            isOrderSubmitting = false
            submitButton.isEnabled = true
            submitButton.text = "অর্ডার নিশ্চিত করুন"
        }
    }

    private fun openWhatsApp(name:String,phone:String,address:String,notes:String) {
        if (settings.optBoolean("maintenance", false)) { toast("দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে"); return }
        if (!toggles.optBoolean("f_s_wa_checkout", true)) { toast("WhatsApp checkout Admin থেকে বন্ধ রাখা হয়েছে"); return }
        val number=settings.optString("whatsapp").ifBlank{settings.optString("phone")}.filter{it.isDigit()};if(number.isBlank()){toast("WhatsApp নম্বর সেট করা নেই");return}
        val sub=subtotal()
        val discount=discountPreview.coerceIn(0.0,sub)
        val afterDiscount=(sub-discount).coerceAtLeast(0.0)
        val threshold=settings.optDouble("free_delivery_threshold",0.0)
        val freeDelivery=threshold>0.0 && afterDiscount>=threshold
        val zoneDel=if(freeDelivery)0.0 else settings.optDouble(if(currentZone=="in")"del_in" else "del_out",if(currentZone=="in")60.0 else 120.0)
        val tax=(afterDiscount*settings.optDouble("tax",0.0)/100.0).roundToInt().toDouble()
        val total=afterDiscount+zoneDel+tax
        val paymentLabel=when(selectedPayment){"bkash"->"বিকাশ";"nagad"->"নগদ";else->"ক্যাশ অন ডেলিভারি"}
        val lines=cart.values.mapIndexed{i,l->"${i+1}. ${l.product.optString("title")}${if(l.size.isNotBlank())" | সাইজ: ${l.size}" else ""}${if(l.color.isNotBlank())" | কালার: ${l.color}" else ""} × ${l.qty} = ৳${money(l.product.optDouble("price")*l.qty)}"}
        val msg=(listOf("নতুন অর্ডার — ${settings.optString("store_name","MM BAZAAR")}","")+lines+listOf("","সাবটোটাল: ৳${money(sub)}")+(if(discount>0)listOf("ডিসকাউন্ট: -৳${money(discount)}")else emptyList())+listOf("ডেলিভারি: ${if(freeDelivery)"ফ্রি" else "৳${money(zoneDel)}"}","ট্যাক্স: ৳${money(tax)}","সর্বমোট: ৳${money(total)}","","নাম: $name","মোবাইল: $phone","ঠিকানা: $address",if(notes.isNotBlank())"নোট: $notes" else "","পেমেন্ট: $paymentLabel")).filter{it.isNotBlank()}.joinToString("\n")
        val uri=Uri.parse("https://wa.me/88${number.removePrefix("88")}?text=${URLEncoder.encode(msg,"UTF-8")}");runCatching{startActivity(Intent(Intent.ACTION_VIEW,uri))}.onFailure{toast("WhatsApp খোলা যায়নি")}
    }

    private fun showOrders() {
        if (api.userId == null && guestOrderIds.isEmpty()) { showAuth(); return }
        lifecycleScope.launch {
            try {
                val rows = if (api.userId != null) {
                    api.selectAll("rpc/get_my_orders_safe", "select=*")
                } else {
                    JSONArray().apply { guestOrderIds.forEach { id -> guestOrderTokens[id]?.takeIf { it.isNotBlank() }?.let { token -> val result = JSONArray(api.rpc("get_guest_orders_with_token", JSONObject().put("p_order_id", id).put("p_access_token", token))); for (j in 0 until result.length()) put(result.getJSONObject(j)) } } }
                }
                val content = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 8, 14, 8) }
                if (rows.length() == 0) {
                    content.addView(TextView(this@MainActivity).apply { text = "আপনি এখনো কোনো অর্ডার করেননি।"; setPadding(12, 24, 12, 24); gravity = Gravity.CENTER; setTextColor(getColor(R.color.text_secondary)) })
                } else {
                    for (i in 0 until rows.length()) {
                        val order = rows.getJSONObject(i)
                        val orderId = order.optString("id")
                        val status = order.optString("status", "unknown")
                        val items = order.optJSONArray("items")
                        val itemSummary = if (items == null) "" else (0 until items.length()).joinToString(", ") { index ->
                            val item = items.optJSONObject(index) ?: JSONObject()
                            "${item.optString("title", "পণ্য")} × ${item.optInt("qty", 1)}"
                        }
                        val card = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(16, 14, 16, 14)
                            background = getDrawable(R.drawable.bg_card_ripple)
                            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 }
                        }
                        val statusLabel = when (status.lowercase()) {
                            "pending" -> "অপেক্ষমাণ"
                            "confirmed" -> "নিশ্চিত"
                            "processing" -> "প্রস্তুত হচ্ছে"
                            "shipped" -> "পথে আছে"
                            "delivered" -> "ডেলিভারি সম্পন্ন"
                            "cancelled" -> "বাতিল"
                            else -> status
                        }
                        card.addView(TextView(this@MainActivity).apply {
                            text = "#${orderId.take(8)}"
                            textSize = 15f
                            setTextColor(getColor(R.color.text_main))
                            setTypeface(null, android.graphics.Typeface.BOLD)
                        })
                        card.addView(TextView(this@MainActivity).apply {
                            text = statusLabel
                            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.RECTANGLE; cornerRadius = 24f; setColor(getColor(R.color.surface_tint)) }
                            setPadding(10, 5, 10, 5)
                            textSize = 12f
                            setTypeface(null, android.graphics.Typeface.BOLD)
                            setTextColor(getColor(when (status.lowercase()) {
                                "delivered", "confirmed" -> R.color.success
                                "cancelled" -> R.color.danger
                                else -> R.color.gold_dark
                            }))
                            setPadding(0, 5, 0, 2)
                        })
                        card.addView(TextView(this@MainActivity).apply {
                            text = "তারিখ: ${order.optString("created_at")}\nমোট: ৳${money(order.optDouble("total_amount"))}"
                            textSize = 13f
                            setTextColor(getColor(R.color.text_secondary))
                            setPadding(0, 5, 0, 7)
                            setLineSpacing(2f, 1f)
                        })
                        if (itemSummary.isNotBlank()) card.addView(TextView(this@MainActivity).apply { text = "আইটেম: $itemSummary"; textSize = 12f; setTextColor(getColor(R.color.text_secondary)) })
                        val courier = order.optJSONObject("courier_info")
                        val tracking = courier?.optString("trackingId").orEmpty()
                        if (tracking.isNotBlank()) card.addView(TextView(this@MainActivity).apply { text = "ট্র্যাকিং: ${courier?.optString("service").orEmpty()} - $tracking"; textSize = 12f; setTextColor(getColor(R.color.success)); setPadding(0, 6, 0, 0) })
                        if (status.equals("pending", true)) {
                            card.addView(Button(this@MainActivity).apply {
                                text = "অর্ডার বাতিল করুন"
                                styleActionButton(this, false)
                                setTextColor(getColor(R.color.danger))
                                setOnClickListener {
                                    AlertDialog.Builder(this@MainActivity).setMessage("আপনি কি এই অর্ডারটি বাতিল করতে চান?")
                                        .setPositiveButton("হ্যাঁ, বাতিল করুন") { _, _ ->
                                            lifecycleScope.launch {
                                                runCatching { api.rpc("cancel_guest_order_with_token", JSONObject().put("p_order_id", orderId).put("p_access_token", guestOrderTokens[orderId] ?: JSONObject.NULL)) }
                                                    .onSuccess { toast("অর্ডার বাতিলের অনুরোধ সফল"); showOrders() }
                                                    .onFailure { toast("অর্ডার বাতিল হয়নি: ${it.message}") }
                                            }
                                        }.setNegativeButton("ফিরে যান", null).show()
                                }
                            })
                        }
                        content.addView(card)
                    }
                }
                val scroll = ScrollView(this@MainActivity).apply { isFillViewport = true; addView(content) }
                createMainPage("আমার অর্ডারসমূহ", scroll, "profile") { showProfile() }
            } catch (e: Exception) {
                toast("অর্ডার লোড হয়নি: ${e.message}")
            }
        }
    }
    private fun trackByPhone() {
        val phoneInput = EditText(this).apply {
            hint = "01XXXXXXXXX"
            inputType = InputType.TYPE_CLASS_PHONE
            styleFormField(this)
        }
        val codeInput = EditText(this).apply {
            hint = "অর্ডার আইডি / কোড লিখুন"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setSingleLine(true)
            styleFormField(this)
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 12, 20, 8)
            addView(TextView(this@MainActivity).apply {
                text = "মোবাইল নম্বর"
                textSize = 13f
                setTextColor(getColor(R.color.text_secondary))
            })
            addView(phoneInput)
            addView(TextView(this@MainActivity).apply {
                text = "অর্ডার আইডি / কোড (কমপক্ষে ১২ অক্ষর)"
                textSize = 13f
                setTextColor(getColor(R.color.text_secondary))
                setPadding(0, 12, 0, 0)
            })
            addView(codeInput)
        }
        val dialog = AlertDialog.Builder(this).setTitle("অর্ডার ট্র্যাক করুন")
            .setView(form).setPositiveButton("খুঁজুন", null).setNegativeButton("বাতিল", null).create()
        dialog.setOnShowListener {
            styleDialogButtons(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val phone = phoneInput.text.toString().filter { it.isDigit() }
                val orderCode = codeInput.text.toString().filter { it.isLetterOrDigit() }.lowercase(Locale.US)
                if (!Regex("^01[3-9][0-9]{8}$").matches(phone)) {
                    toast("সঠিক ১১ ডিজিটের নম্বর দিন")
                    return@setOnClickListener
                }
                if (orderCode.length < 12) {
                    toast("নিরাপত্তার জন্য অর্ডার আইডির কমপক্ষে ১২ অক্ষর দিন")
                    return@setOnClickListener
                }
                dialog.dismiss()
                lifecycleScope.launch {
                    runCatching {
                        val rows = JSONArray(api.rpc(
                            "track_order_by_phone_and_code",
                            JSONObject().put("p_phone", phone).put("p_order_code", orderCode)
                        ))
                        val content = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(14, 8, 14, 8)
                        }
                        if (rows.length() == 0) {
                            content.addView(TextView(this@MainActivity).apply {
                                text = "কোনো অর্ডার পাওয়া যায়নি"
                                gravity = Gravity.CENTER
                                setPadding(12, 24, 12, 24)
                            })
                        } else {
                            val order = rows.getJSONObject(0)
                            val items = order.optJSONArray("items")
                            val summary = if (items == null) "" else (0 until items.length()).joinToString(", ") { index ->
                                val item = items.optJSONObject(index) ?: JSONObject()
                                "${item.optString("title", "পণ্য")} × ${item.optInt("qty", 1)}"
                            }
                            val card = LinearLayout(this@MainActivity).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(12, 10, 12, 10)
                                background = getDrawable(R.drawable.bg_card)
                            }
                            card.addView(TextView(this@MainActivity).apply {
                                text = "#${order.optString("id").take(8)}  •  ${order.optString("status")}"
                                setTextColor(getColor(R.color.text_main))
                                textSize = 15f
                                setTypeface(null, android.graphics.Typeface.BOLD)
                            })
                            card.addView(TextView(this@MainActivity).apply {
                                text = "তারিখ: ${order.optString("created_at")}\nমোট: ৳${money(order.optDouble("total_amount"))}"
                                setTextColor(getColor(R.color.text_secondary))
                                textSize = 12f
                                setPadding(0, 5, 0, 5)
                            })
                            if (summary.isNotBlank()) card.addView(TextView(this@MainActivity).apply {
                                text = "আইটেম: $summary"
                                setTextColor(getColor(R.color.text_secondary))
                                textSize = 12f
                            })
                            val courier = order.optJSONObject("courier_info")
                            val tracking = courier?.optString("trackingId").orEmpty()
                            if (tracking.isNotBlank()) card.addView(TextView(this@MainActivity).apply {
                                text = "ট্র্যাকিং: ${courier?.optString("service").orEmpty()} - $tracking"
                                setTextColor(getColor(R.color.success))
                                setPadding(0, 6, 0, 0)
                            })
                            content.addView(card)
                        }
                        AlertDialog.Builder(this@MainActivity).setTitle("অর্ডারের তথ্য")
                            .setView(ScrollView(this@MainActivity).apply { addView(content) })
                            .setPositiveButton("বন্ধ", null).show()
                    }.onFailure { toast("অর্ডার খুঁজতে সমস্যা হয়েছে: ${it.message}") }
                }
            }
        }
        dialog.show()
    }

    private fun showProfile() {
        if (api.userId == null) {
            profileActions(false)
            return
        }
        lifecycleScope.launch {
            runCatching {
                val rows = api.select("users", "select=*&id=eq.${api.userId}")
                if (rows.length() > 0) userData = rows.getJSONObject(0)
            }
            profileActions(true)
        }
    }

    private fun profileActions(loggedIn: Boolean) {
        profileDialog?.dismiss()
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(16))
        }
        val identity = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = getDrawable(R.drawable.bg_card)
        }
        val displayName = if (loggedIn) userData.optString("name").ifBlank { api.email ?: "আমার অ্যাকাউন্ট" } else "স্বাগতম"
        identity.addView(TextView(this).apply {
            text = if (loggedIn) "আপনার অ্যাকাউন্ট" else "MM BAZAAR অ্যাকাউন্ট"
            textSize = 12f
            setTextColor(getColor(R.color.text_secondary))
        })
        identity.addView(TextView(this).apply {
            text = displayName
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(getColor(R.color.text_main))
            setPadding(0, dp(4), 0, dp(3))
        })
        identity.addView(TextView(this).apply {
            text = if (loggedIn) listOfNotNull(api.email, userData.optString("phone").takeIf { it.isNotBlank() }).joinToString("  •  ") else "লগইন করে অর্ডার ও প্রোফাইল পরিচালনা করুন"
            textSize = 12f
            setTextColor(getColor(R.color.text_secondary))
        })
        if (loggedIn) {
            identity.addView(TextView(this).apply {
                text = "★  Loyalty Points: ${userData.optInt("loyalty_points")}"
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(getColor(R.color.gold_dark))
                setPadding(0, dp(12), 0, 0)
            })
        }
        content.addView(identity)
        fun section(title: String) {
            content.addView(TextView(this).apply {
                text = title
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(getColor(R.color.text_secondary))
                setPadding(dp(2), dp(18), 0, dp(7))
            })
        }
        fun action(title: String, onClick: () -> Unit, destructive: Boolean = false) {
            val button = Button(this).apply {
                text = title
                gravity = Gravity.CENTER_VERTICAL
                styleActionButton(this, false)
                setTextColor(getColor(if (destructive) R.color.danger else R.color.text_main))
                contentDescription = title
                val icon = actionIconFor(title)
                if (icon != 0) {
                    val drawable = androidx.core.content.ContextCompat.getDrawable(this@MainActivity, icon)?.mutate()
                    drawable?.setBounds(0, 0, dp(20), dp(20))
                    setCompoundDrawables(drawable, null, null, null)
                    compoundDrawablePadding = dp(12)
                }
                setOnClickListener { onClick() }
            }
            content.addView(button, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        }
        section(if (loggedIn) "অ্যাকাউন্ট" else "শুরু করুন")
        if (loggedIn) {
            action("প্রোফাইল সম্পাদনা", { editProfile() })
            action("আমার অর্ডার", { showOrders() })
            action("অর্ডার ট্র্যাক করুন", { trackByPhone() })
            action("কাস্টমার সাপোর্ট চ্যাট", { openChat() })
        } else {
            action("লগইন / নতুন অ্যাকাউন্ট", { showAuth() })
            action("আমার অর্ডারসমূহ", { showOrders() })
            action("অর্ডার ট্র্যাক করুন", { trackByPhone() })
        }
        section("সহায়তা ও তথ্য")
        action("রিটার্ন পলিসি", { showPolicy("policy_return", "রিটার্ন পলিসি") })
        action("প্রাইভেসি পলিসি", { showPolicy("policy_privacy", "প্রাইভেসি পলিসি") })
        action("আমাদের সম্পর্কে", { showPolicy("policy_about", "আমাদের সম্পর্কে") })
        action("হটলাইন কল", { callHelpline() })
        section("আমাদের সঙ্গে যুক্ত থাকুন")
        action("Facebook পেজ", { openExternal("https://www.facebook.com/profile.php?id=61596001466743") })
        action("YouTube চ্যানেল", { openExternal("https://www.youtube.com/@mm-bazaar") })
        action("TikTok", { openExternal("https://www.tiktok.com/@mmbazaar2026") })
        action("Google Business Profile", { openExternal("https://share.google/5HJY8f60n2tOjSrXX") })
        if (loggedIn) {
            section("সেশন")
            action("লগআউট", {
                lifecycleScope.launch {
                    runCatching {
                        api.signOut()
                        userData = JSONObject()
                        toast("লগআউট হয়েছে")
                        profileDialog?.dismiss()
                        profileActions(false)
                    }.onFailure { toast(it.message ?: "লগআউট ব্যর্থ") }
                }
            }, true)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        createMainPage("প্রোফাইল", scroll, "profile")
    }

    private fun openExternal(url:String){ runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure { toast("লিংক খোলা যায়নি") } }
    private fun callHelpline(){ val phone=settings.optString("phone","01937175424").filter{it.isDigit()}; runCatching { startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:$phone"))) }.onFailure { toast("ফোন অ্যাপ খোলা যায়নি") } }
    private fun showPolicy(key:String,title:String){ AlertDialog.Builder(this).setTitle(title).setMessage(settings.optString(key).ifBlank{"তথ্য পাওয়া যায়নি"}).setPositiveButton("বন্ধ",null).show() }

    private fun editProfile(){val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)};val name=EditText(this).apply{hint="নাম";inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS;setText(userData.optString("name"));styleFormField(this)};val phone=EditText(this).apply{hint="মোবাইল";inputType=InputType.TYPE_CLASS_PHONE;filters=arrayOf(android.text.InputFilter.LengthFilter(11));setText(userData.optString("phone"));styleFormField(this)};val address=EditText(this).apply{hint="ঠিকানা";minLines=2;setText(userData.optString("address"));styleFormField(this)};box.addView(name);box.addView(phone);box.addView(address);val d=AlertDialog.Builder(this).setTitle("প্রোফাইল আপডেট").setView(box).setPositiveButton("সংরক্ষণ",null).setNegativeButton("বাতিল",null).create();d.setOnShowListener{styleDialogButtons(d);d.getButton(-1).setOnClickListener{val ph=phone.text.toString().filter{it.isDigit()};if(!Regex("^01[3-9][0-9]{8}$").matches(ph)){toast("সঠিক ১১ ডিজিটের ফোন দিন");return@setOnClickListener};lifecycleScope.launch{runCatching{api.update("users","id=eq.${api.userId}",JSONObject().put("name",name.text.toString().trim()).put("phone",ph).put("address",address.text.toString().trim()));userData.put("name",name.text.toString().trim()).put("phone",ph).put("address",address.text.toString().trim());d.dismiss();toast("প্রোফাইল আপডেট হয়েছে")}.onFailure{toast("আপডেট হয়নি: ${it.message}")}}}};d.show()}
    private fun showOrderSuccess(orderId: String) {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(28, 28, 28, 28) }
        content.addView(TextView(this).apply { text = "✓"; textSize = 54f; gravity = Gravity.CENTER; setTextColor(getColor(R.color.success)) })
        content.addView(TextView(this).apply { text = "আপনার অর্ডার গ্রহণ করা হয়েছে"; textSize = 20f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(getColor(R.color.text_main)); setPadding(0, 12, 0, 8) })
        content.addView(TextView(this).apply { text = "অর্ডার আইডি: ${orderId.take(18)}"; textSize = 14f; gravity = Gravity.CENTER; setTextColor(getColor(R.color.text_secondary)); setPadding(0, 8, 0, 24) })
        val orders = Button(this).apply { text = "আমার অর্ডারসমূহ"; styleActionButton(this, true); setOnClickListener { showOrders() } }
        val home = Button(this).apply { text = "হোমে ফিরুন"; styleActionButton(this, false); setOnClickListener { showHomeTab() } }
        content.addView(orders, LinearLayout.LayoutParams(-1, dpForMainPage(50)).apply { setMargins(0, 8, 0, 4) })
        content.addView(home, LinearLayout.LayoutParams(-1, dpForMainPage(50)).apply { setMargins(0, 4, 0, 8) })
        createMainPage("অর্ডার সফল হয়েছে", content, "checkout") { showHomeTab() }
    }

    private fun showAuth() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 8, 20, 0)
        }
        var signupMode = false
        val name = EditText(this).apply { hint = "নাম (নতুন অ্যাকাউন্ট)"; visibility = View.GONE; styleFormField(this) }
        val phone = EditText(this).apply { hint = "মোবাইল (নতুন অ্যাকাউন্ট)"; inputType = InputType.TYPE_CLASS_PHONE; filters = arrayOf(android.text.InputFilter.LengthFilter(11)); visibility = View.GONE; styleFormField(this) }
        val email = EditText(this).apply { hint = "ইমেইল"; inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS; styleFormField(this) }
        val pass = EditText(this).apply { hint = "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)"; inputType = 129; styleFormField(this) }
        val forgot = TextView(this).apply {
            text = "পাসওয়ার্ড ভুলে গেছেন?"
            setTextColor(getColor(R.color.gold_dark))
            setPadding(0, 12, 0, 4)
            setOnClickListener {
                val address = email.text.toString().trim()
                if (address.isBlank()) toast("আগে ইমেইল লিখুন") else lifecycleScope.launch {
                    runCatching { api.resetPasswordForEmail(address); toast("পাসওয়ার্ড রিসেট লিংক পাঠানো হয়েছে") }
                        .onFailure { toast(it.message ?: "ব্যর্থ") }
                }
            }
        }
        box.addView(name); box.addView(phone); box.addView(email); box.addView(pass); box.addView(forgot)
        val returnTab = activeMainTab
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(box) }
        val pageContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pageContent.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(16, 8, 16, 12) }
        val submit = Button(this).apply { text = "লগইন করুন"; styleActionButton(this, true) }
        val switch = Button(this).apply { text = "নতুন অ্যাকাউন্ট খুলুন"; styleActionButton(this, false) }
        actions.addView(submit, LinearLayout.LayoutParams(0, dpForMainPage(50), 1f).apply { setMargins(3, 0, 5, 0) })
        actions.addView(switch, LinearLayout.LayoutParams(0, dpForMainPage(50), 1f).apply { setMargins(5, 0, 3, 0) })
        pageContent.addView(actions)
        fun updateMode() {
            name.visibility = if (signupMode) View.VISIBLE else View.GONE
            phone.visibility = if (signupMode) View.VISIBLE else View.GONE
            forgot.visibility = if (signupMode) View.GONE else View.VISIBLE
            submit.text = if (signupMode) "রেজিস্ট্রেশন করুন" else "লগইন করুন"
            switch.text = if (signupMode) "লগইনে ফিরে যান" else "নতুন অ্যাকাউন্ট খুলুন"
        }
        submit.setOnClickListener { doAuth(email.text.toString(), pass.text.toString(), name.text.toString(), phone.text.toString(), signupMode, submit) }
        switch.setOnClickListener { signupMode = !signupMode; updateMode() }
        updateMode()
        createMainPage("লগইন / রেজিস্ট্রেশন", pageContent, returnTab) {
            when (returnTab) { "cart" -> showCart(); "profile" -> showProfile(); "checkout" -> showCart(); else -> showHomeTab() }
        }
    }
    private fun doAuth(email:String,password:String,name:String,phone:String,signup:Boolean,submit:Button){
        if(isAuthSubmitting)return
        val cleanEmail=email.trim()
        if(!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()){toast("সঠিক ইমেইল ঠিকানা দিন");return}
        if(password.isBlank()){toast("পাসওয়ার্ড লিখুন");return}
        isAuthSubmitting=true
        submit.isEnabled=false
        lifecycleScope.launch {
            runCatching {
                if(signup){
                    if(name.isBlank()||!Regex("^01[3-9][0-9]{8}$").matches(phone.filter{it.isDigit()}))throw IllegalArgumentException("নাম ও সঠিক ১১ ডিজিটের ফোন দিন")
                    if(password.length<6)throw IllegalArgumentException("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে")
                    api.signUp(cleanEmail,password,name.trim(),phone.filter{it.isDigit()})
                } else api.signIn(cleanEmail,password)
                refreshUserData()
                toast(if(signup)"অ্যাকাউন্ট তৈরি হয়েছে" else "লগইন সফল")
                showProfile()
            }.onFailure{toast(it.message?: "লগইন ব্যর্থ")}
            isAuthSubmitting=false
            submit.isEnabled=true
            submit.text=if(signup)"রেজিস্ট্রেশন করুন" else "লগইন করুন"
        }
    }
    private fun openReview(p:JSONObject){
        if(api.userId==null){showAuth();return}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)}
        val rating=RatingBar(this).apply{numStars=5;stepSize=1f;rating=5f}
        val text=EditText(this).apply{hint="আপনার মন্তব্য লিখুন";minLines=3;gravity=Gravity.TOP;styleFormField(this)}
        box.addView(label("আপনার রেটিং"));box.addView(rating);box.addView(text)
        val dialog=AlertDialog.Builder(this).setTitle("রিভিউ লিখুন").setView(box).setPositiveButton("জমা দিন",null).setNegativeButton("বাতিল",null).create()
        dialog.setOnShowListener{styleDialogButtons(dialog);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val comment=text.text.toString().trim()
            if(comment.isBlank()){toast("রিভিউ লিখুন");return@setOnClickListener}
            lifecycleScope.launch{runCatching{
                api.rpc("submit_review_atomic",JSONObject().put("p_product_id",p.optString("id")).put("p_user_name",userData.optString("name","গ্রাহক")).put("p_rating",rating.rating.toDouble()).put("p_text",comment))
                toast("রিভিউ জমা হয়েছে");dialog.dismiss()
                val reviewView = activeReviewView
                if (reviewView != null && activeReviewProductId == p.optString("id")) loadProductReviews(p.optString("id"), reviewView)
            }.onFailure{toast("রিভিউ হয়নি: ${it.message}")}}
        }}
        dialog.show()
    }
    private fun createChatNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(chatNotificationChannelId, "কাস্টমার সাপোর্ট মেসেজ", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "MM BAZAAR কাস্টমার সাপোর্টের নতুন মেসেজ"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestChatNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 732)
        }
    }

    private fun notifyLatestIncomingChatMessage() {
        val uid = api.userId ?: return
        if (activeChatView != null) return
        lifecycleScope.launch {
            runCatching {
                val rows = api.select("chat_messages", "select=id,sender_id,text,timestamp&chat_id=eq.$uid&order=timestamp.desc&limit=1")
                if (rows.length() == 0) return@launch
                val message = rows.getJSONObject(0)
                if (message.optString("sender_id") == uid) return@launch
                val messageKey = message.optString("id").ifBlank { message.optString("timestamp") + message.optString("text") }
                val prefsKey = "last_chat_notification_key"
                if (messageKey.isBlank() || prefs.getString(prefsKey, "") == messageKey) return@launch
                prefs.edit().putString(prefsKey, messageKey).apply()
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return@launch
                val openIntent = Intent(this@MainActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("open_chat", true)
                }
                val pending = PendingIntent.getActivity(this@MainActivity, 733, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification = NotificationCompat.Builder(this@MainActivity, chatNotificationChannelId)
                    .setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setContentTitle("MM BAZAAR সাপোর্ট")
                    .setContentText(message.optString("text").ifBlank { "আপনার নতুন মেসেজ এসেছে" })
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message.optString("text").ifBlank { "আপনার নতুন মেসেজ এসেছে" }))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pending)
                    .build()
                NotificationManagerCompat.from(this@MainActivity).notify(734, notification)
            }
        }
    }

    private fun refreshChatBadge() {
        val uid = api.userId
        if (uid.isNullOrBlank()) { b.tvHeaderChat.text = ""; return }
        lifecycleScope.launch {
            runCatching {
                val rows = api.select("chats", "select=unread_for_user&id=eq.$uid&limit=1")
                val unread = rows.length() > 0 && rows.optJSONObject(0)?.optBoolean("unread_for_user", false) == true
                b.tvHeaderChat.text = if (unread) "1" else ""
                b.tvHeaderChat.contentDescription = if (unread) "কাস্টমার চ্যাট, নতুন মেসেজ আছে" else "কাস্টমার চ্যাট"
            }
        }
    }

    private fun openChat() {
        val uid = api.userId
        if (uid.isNullOrBlank()) { showAuth(); return }
        val returnTab = activeMainTab
        requestChatNotificationPermission()
        lifecycleScope.launch {
            runCatching { api.update("chats", "id=eq.$uid", JSONObject().put("unread_for_user", false)) }
            runCatching { api.update("chat_messages", "chat_id=eq.$uid&sender_id=eq.admin&read_at=is.null", JSONObject().put("read_at", nowIso())) }
            runCatching { api.upsert("chat_presence", JSONObject().put("chat_id", uid).put("user_id", uid).put("role", "customer").put("is_online", true).put("typing_until", JSONObject.NULL).put("last_seen_at", JSONObject.NULL).put("updated_at", nowIso())) }
            refreshChatBadge()
        }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 8, 12, 8) }
        val chatStatus = TextView(this).apply { text = "সাপোর্ট স্ট্যাটাস লোড হচ্ছে..."; textSize = 11f; setTextColor(getColor(R.color.text_secondary)); setPadding(8, 4, 8, 8) }
        activeChatStatusView = chatStatus
        content.addView(chatStatus)
        val messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 12, 10, 12)
            addView(TextView(this@MainActivity).apply {
                text = "চ্যাট লোড হচ্ছে…"
                setTextColor(getColor(R.color.text_secondary))
                gravity = Gravity.CENTER
                setPadding(12, 24, 12, 24)
            })
        }
        val chatScroll = ScrollView(this).apply { isFillViewport = true; addView(messages) }
        content.addView(chatScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        activeChatReplyToId = ""
        val replyPreview = TextView(this).apply { visibility = View.GONE; setTextColor(getColor(R.color.gold_dark)); textSize = 12f; setPadding(8, 6, 8, 2); setOnClickListener { activeChatReplyToId = ""; visibility = View.GONE } }
        activeChatReplyPreview = replyPreview
        content.addView(replyPreview)
        val composer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 8, 0, 4) }
        val input = EditText(this).apply {
            hint = "মেসেজ লিখুন"
            minLines = 1
            maxLines = 4
            gravity = Gravity.TOP
            styleFormField(this)
        }
        val send = ImageButton(this).apply {
            setImageResource(R.drawable.ic_chat_send)
            background = getDrawable(R.drawable.bg_card_ripple)
            contentDescription = "মেসেজ পাঠান"
            setColorFilter(getColor(R.color.gold_dark))
            layoutParams = LinearLayout.LayoutParams(dpForMainPage(52), dpForMainPage(52)).apply { setMargins(8, 0, 0, 0) }
        }
        val mic = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_btn_speak_now)
            background = getDrawable(R.drawable.bg_card_ripple)
            contentDescription = "ভয়েস মেসেজ রেকর্ড করুন"
            setColorFilter(getColor(R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(dpForMainPage(44), dpForMainPage(48)).apply { setMargins(2, 0, 2, 0) }
        }
        mic.setOnClickListener {
            if (chatRecorder != null) {
                stopChatVoiceRecording()
                mic.setColorFilter(getColor(R.color.text_secondary))
                mic.contentDescription = "ভয়েস মেসেজ রেকর্ড করুন"
            } else {
                recordingChatId = uid
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    beginChatVoiceRecording()
                    mic.setColorFilter(getColor(R.color.danger))
                    mic.contentDescription = "রেকর্ডিং বন্ধ করে পাঠান"
                } else recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        val attach = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_add)
            background = getDrawable(R.drawable.bg_card_ripple)
            contentDescription = "ছবি, ভিডিও বা ফাইল যুক্ত করুন"
            setColorFilter(getColor(R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(dpForMainPage(44), dpForMainPage(48)).apply { setMargins(4, 0, 4, 0) }
        }
        attach.setOnClickListener {
            val pick = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*", "audio/*", "application/pdf", "text/plain"))
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(pick, "চ্যাটে ফাইল নির্বাচন করুন"), 735)
        }
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val now = System.currentTimeMillis()
                if (now - lastChatTypingUpdate > 1500L) {
                    lastChatTypingUpdate = now
                    lifecycleScope.launch {
                        runCatching {
                            val typingUntil = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                                .format(Date(now + 5000L))
                            api.upsert("chat_presence", JSONObject().put("chat_id", uid).put("user_id", uid)
                                .put("role", "customer").put("is_online", true).put("typing_until", typingUntil)
                                .put("updated_at", nowIso()))
                        }
                    }
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        composer.addView(mic)
        composer.addView(attach)
        composer.addView(send)
        content.addView(composer)
        send.setOnClickListener {
            val msg = input.text.toString().trim()
            if (msg.isNotBlank()) {
                send.isEnabled = false
                lifecycleScope.launch {
                    runCatching {
                        val now = nowIso()
                        api.upsert("chats", JSONObject().put("id", uid).put("user_id", uid)
                            .put("user_name", userData.optString("name", api.email))
                            .put("phone", userData.optString("phone")).put("email", api.email)
                            .put("last_message", msg).put("unread_for_admin", true)
                            .put("unread_for_user", false).put("updated_at", now))
                        val payload = JSONObject().put("chat_id", uid)
                            .put("sender_id", uid).put("text", msg).put("timestamp", now)
                        if (activeChatReplyToId.isNotBlank()) payload.put("reply_to_id", activeChatReplyToId)
                        api.insert("chat_messages", payload)
                        activeChatReplyToId = ""
                        replyPreview.visibility = View.GONE
                        input.text.clear()
                        loadChat(uid, messages)
                    }.onFailure { toast("মেসেজ পাঠানো যায়নি: ${it.message}") }
                    send.isEnabled = true
                }
            }
        }
        createMainPage("কাস্টমার সাপোর্ট", content, returnTab) {
            stopChatPresenceHeartbeat(uid)
            activeChatStatusView = null
            activeChatView = null
            when (returnTab) {
                "catalog" -> showCategoryPage()
                "cart" -> showCart()
                "wishlist" -> showWishlist()
                "profile" -> showProfile()
                else -> showHomeTab()
            }
        }
        activeChatView = messages
        startChatPresenceHeartbeat(uid)
        loadChat(uid, messages)
    }

    private fun startChatPresenceHeartbeat(uid: String) {
        chatPresenceRunnable?.let { chatPresenceHandler.removeCallbacks(it) }
        val task = object : Runnable {
            override fun run() {
                if (activeChatView == null || api.userId != uid) return
                lifecycleScope.launch {
                    runCatching {
                        api.upsert("chat_presence", JSONObject().put("chat_id", uid).put("user_id", uid)
                            .put("role", "customer").put("is_online", true).put("typing_until", JSONObject.NULL)
                            .put("updated_at", nowIso()))
                    }
                }
                chatPresenceHandler.postDelayed(this, 20000L)
            }
        }
        chatPresenceRunnable = task
        chatPresenceHandler.postDelayed(task, 20000L)
    }

    private fun stopChatPresenceHeartbeat(uid: String) {
        chatPresenceRunnable?.let { chatPresenceHandler.removeCallbacks(it) }
        chatPresenceRunnable = null
        lifecycleScope.launch {
            runCatching {
                api.upsert("chat_presence", JSONObject().put("chat_id", uid).put("user_id", uid)
                    .put("role", "customer").put("is_online", false).put("typing_until", JSONObject.NULL)
                    .put("last_seen_at", nowIso()).put("updated_at", nowIso()))
            }
        }
    }

    private fun beginChatVoiceRecording() {
        runCatching {
            val output = File(cacheDir, "chat-voice-${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else MediaRecorder()
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(output.absolutePath)
            recorder.prepare()
            recorder.start()
            chatRecorder = recorder
            chatRecordingFile = output
            toast("ভয়েস রেকর্ড হচ্ছে। আবার মাইক্রোফোন চাপলে পাঠানো হবে")
        }.onFailure {
            chatRecorder?.release()
            chatRecorder = null
            toast("রেকর্ডিং শুরু করা যায়নি: ${it.message}")
        }
    }

    private fun stopChatVoiceRecording() {
        val recorder = chatRecorder ?: return
        val file = chatRecordingFile
        val uid = recordingChatId
        chatRecorder = null
        runCatching { recorder.stop() }.onFailure { toast("রেকর্ডিং সংরক্ষণ করা যায়নি") }
        recorder.release()
        chatRecordingFile = null
        if (file == null || uid.isNullOrBlank() || !file.exists() || file.length() == 0L) return
        lifecycleScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                val name = file.name
                val path = api.uploadChatAttachment(uid, name, "audio/mp4", bytes)
                val now = nowIso()
                api.insert("chat_messages", JSONObject().put("chat_id", uid).put("sender_id", uid)
                    .put("text", "").put("message_type", "voice").put("attachment_path", path)
                    .put("attachment_name", "ভয়েস মেসেজ").put("attachment_mime", "audio/mp4")
                    .put("attachment_size", bytes.size).put("timestamp", now))
                api.update("chats", "id=eq.$uid", JSONObject().put("last_message", "🎤 ভয়েস মেসেজ")
                    .put("unread_for_admin", true).put("unread_for_user", false).put("updated_at", now))
                (activeChatView as? LinearLayout)?.let { loadChat(uid, it) }
                toast("ভয়েস মেসেজ পাঠানো হয়েছে")
            }.onFailure { toast("ভয়েস মেসেজ পাঠানো যায়নি: ${it.message}") }
            file.delete()
        }
    }

    private fun loadChat(uid:String,target:LinearLayout){
        lifecycleScope.launch{runCatching{
            val a=api.select("chat_messages","select=*&chat_id=eq.$uid&order=timestamp.desc&limit=100")
            val starredRows = api.select("chat_message_stars", "select=message_id&chat_id=eq.$uid&user_id=eq.$uid")
            val starredMessageIds = HashSet<String>().apply {
                for (index in 0 until starredRows.length()) add(starredRows.getJSONObject(index).optString("message_id"))
            }
            val staffPresence = api.select("chat_presence", "select=is_online,typing_until,last_seen_at&chat_id=eq.$uid&role=eq.staff&limit=1")
            val staff = staffPresence.optJSONObject(0)
            val typingUntil = staff?.optString("typing_until").orEmpty()
            val typingActive = runCatching {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                    .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                    .parse(typingUntil)?.time?.let { it > System.currentTimeMillis() } == true
            }.getOrDefault(false)
            activeChatStatusView?.text = when {
                typingActive -> "সাপোর্ট টিম লিখছে..."
                staff?.optBoolean("is_online", false) == true -> "সাপোর্ট টিম অনলাইনে"
                else -> "সাপোর্ট টিমকে মেসেজ পাঠান"
            }
            target.removeAllViews()
            if(a.length()==0){
                target.addView(TextView(this@MainActivity).apply{text="এখনো কোনো মেসেজ নেই";gravity=Gravity.CENTER;setTextColor(getColor(R.color.text_secondary));setPadding(12,28,12,28)})
            } else {
                val density=resources.displayMetrics.density
                fun dp(value:Int)=(value*density).toInt()
                val messageById = HashMap<String, JSONObject>()
                for (index in 0 until a.length()) { val row = a.getJSONObject(index); messageById[row.optString("id")] = row }
                for(i in 0 until a.length()){
                    val message=a.getJSONObject(i)
                    val mine=message.optString("sender_id")==uid
                    val attachmentPath = message.optString("attachment_path")
                    val messageType = message.optString("message_type", "text")
                    val attachmentLabel = when (messageType) {
                        "image" -> "📷 ছবি খুলুন"
                        "video" -> "🎬 ভিডিও খুলুন"
                        "audio", "voice" -> "🎵 অডিও শুনুন"
                        "document" -> "📎 " + message.optString("attachment_name", "ডকুমেন্ট")
                        else -> ""
                    }
                    val bubble=TextView(this@MainActivity).apply{
                        val reply = messageById[message.optString("reply_to_id")]
                        val replyText = reply?.optString("text").orEmpty()
                        text=(if (starredMessageIds.contains(message.optString("id"))) "⭐ " else "") + (if (reply != null) "↪ " + replyText.take(70) + "\\n" else "") + message.optString("text").ifBlank { attachmentLabel } + if (mine) if (message.optString("read_at").isNotBlank()) "  ✓✓" else "  ✓" else ""
                        textSize=14f
                        setTextColor(getColor(R.color.text_main))
                        setPadding(dp(13),dp(10),dp(13),dp(10))
                        maxWidth=(resources.displayMetrics.widthPixels*.72f).toInt()
                        background=android.graphics.drawable.GradientDrawable().apply{
                            shape=android.graphics.drawable.GradientDrawable.RECTANGLE
                            cornerRadius=dp(16).toFloat()
                            setColor(getColor(if(mine) R.color.surface_tint else R.color.surface))
                            setStroke(dp(1),getColor(R.color.border))
                        }
                    }
                    if (attachmentPath.isNotBlank()) bubble.setOnClickListener {
                        lifecycleScope.launch {
                            runCatching {
                                val signedUrl = api.createChatAttachmentSignedUrl(attachmentPath)
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl)))
                            }.onFailure { toast("ফাইল খোলা যায়নি") }
                        }
                    }
                    bubble.setOnLongClickListener {
                        val ownMessage = message.optString("sender_id") == uid && message.optString("deleted_at").isBlank()
                        val options = if (ownMessage) arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "সম্পাদনা", "মুছে ফেলুন", "ফরওয়ার্ড", "মেসেজ কপি করুন")
                            else arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "ফরওয়ার্ড", "মেসেজ কপি করুন")
                        AlertDialog.Builder(this@MainActivity).setItems(options) { _, which ->
                            when (options[which]) {
                                "উত্তর দিন" -> {
                                    activeChatReplyToId = message.optString("id")
                                    activeChatReplyPreview?.text = "↪ " + message.optString("text").ifBlank { message.optString("attachment_name", "সংযুক্ত মেসেজ") } + "  •  বন্ধ করতে ট্যাপ করুন"
                                    activeChatReplyPreview?.visibility = View.VISIBLE
                                }
                                "❤️ রিঅ্যাক্ট" -> lifecycleScope.launch {
                                    runCatching {
                                        val messageId = message.optString("id")
                                        val existing = api.select("chat_message_reactions", "select=id&chat_id=eq.$uid&message_id=eq.$messageId&user_id=eq.$uid&reaction=eq.%E2%9D%A4%EF%B8%8F&limit=1")
                                        if (existing.length() > 0) api.delete("chat_message_reactions", "id=eq.${existing.getJSONObject(0).optString("id")}")
                                        else api.insert("chat_message_reactions", JSONObject().put("chat_id", uid).put("message_id", messageId).put("user_id", uid).put("reaction", "❤️"))
                                    }.onSuccess { toast("❤️ রিঅ্যাকশন আপডেট হয়েছে"); loadChat(uid, target) }
                                        .onFailure { toast("রিঅ্যাকশন দেওয়া যায়নি") }
                                }
                                "⭐ Star / Unstar" -> lifecycleScope.launch {
                                    runCatching {
                                        val messageId = message.optString("id")
                                        val existing = api.select("chat_message_stars", "select=id&chat_id=eq.$uid&message_id=eq.$messageId&user_id=eq.$uid&limit=1")
                                        if (existing.length() > 0) {
                                            api.delete("chat_message_stars", "id=eq.${existing.getJSONObject(0).optString("id")}")
                                        } else {
                                            api.insert("chat_message_stars", JSONObject().put("chat_id", uid).put("message_id", messageId).put("user_id", uid))
                                        }
                                    }.onSuccess { toast("⭐ Starred মেসেজ আপডেট হয়েছে"); loadChat(uid, target) }
                                        .onFailure { toast("Starred মেসেজ সংরক্ষণ হয়নি") }
                                }
                                "সম্পাদনা" -> {
                                    val editor = EditText(this@MainActivity).apply {
                                        setText(message.optString("text"))
                                        setSelection(text.length)
                                    }
                                    AlertDialog.Builder(this@MainActivity).setTitle("মেসেজ সম্পাদনা").setView(editor)
                                        .setNegativeButton("বাতিল", null)
                                        .setPositiveButton("সংরক্ষণ") { _, _ ->
                                            lifecycleScope.launch {
                                                runCatching {
                                                    api.update("chat_messages", "id=eq.${message.optString("id")}&chat_id=eq.$uid&sender_id=eq.$uid&deleted_at=is.null",
                                                        JSONObject().put("text", editor.text.toString().trim()).put("edited_at", nowIso()))
                                                }.onSuccess { loadChat(uid, target) }.onFailure { toast("১৫ মিনিটের মধ্যে নিজের টেক্সট মেসেজ সম্পাদনা করুন") }
                                            }
                                        }.show()
                                }
                                "মুছে ফেলুন" -> AlertDialog.Builder(this@MainActivity).setMessage("এই মেসেজটি মুছে ফেলবেন?")
                                    .setNegativeButton("না", null).setPositiveButton("মুছুন") { _, _ ->
                                        lifecycleScope.launch {
                                            runCatching {
                                                api.update("chat_messages", "id=eq.${message.optString("id")}&chat_id=eq.$uid&sender_id=eq.$uid&deleted_at=is.null",
                                                    JSONObject().put("text", "এই মেসেজটি মুছে ফেলা হয়েছে").put("deleted_at", nowIso()))
                                            }.onSuccess { loadChat(uid, target) }.onFailure { toast("মেসেজ মুছতে পারেনি") }
                                        }
                                    }.show()
                                "ফরওয়ার্ড" -> lifecycleScope.launch {
                                    runCatching {
                                        val forwarded = "↪ ফরওয়ার্ডেড: " + message.optString("text").ifBlank { message.optString("attachment_name", "সংযুক্ত মেসেজ") }
                                        api.insert("chat_messages", JSONObject().put("chat_id", uid).put("sender_id", uid).put("text", forwarded).put("timestamp", nowIso()))
                                        api.update("chats", "id=eq.$uid", JSONObject().put("last_message", forwarded).put("unread_for_admin", true).put("updated_at", nowIso()))
                                    }.onSuccess { loadChat(uid, target) }.onFailure { toast("ফরওয়ার্ড করা যায়নি") }
                                }
                                "মেসেজ কপি করুন" -> {
                                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("chat message", message.optString("text")))
                                    toast("মেসেজ কপি হয়েছে")
                                }
                            }
                        }.show()
                        true
                    }
                    val row=LinearLayout(this@MainActivity).apply{
                        orientation=LinearLayout.HORIZONTAL
                        gravity=if(mine) Gravity.END else Gravity.START
                        setPadding(0,dp(3),0,dp(3))
                        addView(bubble)
                    }
                    target.addView(row,LinearLayout.LayoutParams(-1,-2))
                }
            }
            target.post { (target.parent as? ScrollView)?.fullScroll(View.FOCUS_DOWN) }
        }.onFailure {
            target.removeAllViews()
            target.addView(TextView(this@MainActivity).apply{text="মেসেজ লোড করা যায়নি";setTextColor(getColor(R.color.danger));setPadding(12,20,12,20)})
        }}
    }

    private fun stringArray(a:JSONArray?):List<String> = if(a==null) emptyList() else (0 until a.length()).map{a.optString(it)}.filter{it.isNotBlank()}
    private fun spinnerAdapter(items:List<String>)=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,items)
    private fun actionIconFor(label: String): Int {
        val value = label.lowercase(Locale.ROOT)
        return when {
            "কার্টে যোগ" in value -> R.drawable.ic_product_add
            "এখনই কিনুন" in value -> R.drawable.ic_product_buy
            "শেয়ার" in value -> R.drawable.ic_action_share
            "রিভিউ" in value || "রেটিং" in value -> R.drawable.ic_action_review
            "চেকআউট" in value || "শপিং করুন" in value -> R.drawable.ic_action_checkout
            "কুপন" in value -> R.drawable.ic_action_coupon
            "কপি" in value -> R.drawable.ic_action_copy
            "নিশ্চিত" in value || "জমা দিন" in value || "সংরক্ষণ" in value -> R.drawable.ic_action_confirm
            "whatsapp" in value -> R.drawable.ic_action_whatsapp
            "বাতিল" in value || "বাদ দিন" in value -> R.drawable.ic_action_cancel
            "ট্র্যাক" in value -> R.drawable.ic_action_track
            "সম্পাদনা" in value || "আপডেট" in value -> R.drawable.ic_action_edit
            "অর্ডার" in value -> R.drawable.ic_action_orders
            "খুঁজুন" in value -> R.drawable.ic_action_track
            "চ্যাট" in value || "সাপোর্ট" in value -> R.drawable.ic_header_chat
            "লগইন" in value || "অ্যাকাউন্ট খুলুন" in value || "রেজিস্ট্রেশন" in value -> R.drawable.ic_action_login
            "রিটার্ন" in value -> R.drawable.ic_action_return
            "প্রাইভেসি" in value -> R.drawable.ic_action_privacy
            "সম্পর্কে" in value || "তথ্য" in value -> R.drawable.ic_action_info
            "হটলাইন" in value || "ফোন" in value || "কল" in value -> R.drawable.ic_header_phone
            "facebook" in value -> R.drawable.ic_action_facebook
            "youtube" in value -> R.drawable.ic_action_youtube
            "tiktok" in value -> R.drawable.ic_action_tiktok
            "google business" in value || "লোকেশন" in value || "ঠিকানা" in value -> R.drawable.ic_action_location
            "লগআউট" in value -> R.drawable.ic_action_logout
            "হোমে ফিরুন" in value || "হোম" == value -> R.drawable.ic_nav_home
            "ফিল্টার" in value || "সাজান" in value -> R.drawable.ic_action_filter
            "আরও পণ্য" in value -> R.drawable.ic_action_more_products
            "রিসেট" in value || "রিফ্রেশ" in value -> R.drawable.ic_action_refresh
            else -> 0
        }
    }

    private fun styleActionButton(button: Button, primary: Boolean = true) {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        button.isAllCaps = false
        button.minHeight = dp(48)
        button.minimumHeight = dp(48)
        button.setPadding(dp(12), dp(9), dp(12), dp(9))
        button.textSize = 13f
        button.typeface = android.graphics.Typeface.DEFAULT_BOLD
        button.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(getColor(if (primary) R.color.gold else R.color.surface_tint))
            setStroke(dp(1), getColor(if (primary) R.color.gold_dark else R.color.border))
        }
        button.setTextColor(getColor(if (primary) R.color.surface else R.color.text_main))
        val iconRes = actionIconFor(button.text?.toString().orEmpty())
        if (iconRes != 0) {
            val icon = androidx.core.content.ContextCompat.getDrawable(this, iconRes)?.mutate()
            icon?.setBounds(0, 0, dp(18), dp(18))
            button.setCompoundDrawables(icon, null, null, null)
            button.compoundDrawablePadding = dp(7)
        }
        button.stateListAnimator = null
    }

    private fun styleDialogButtons(dialog: AlertDialog) {
        styleActionButton(dialog.getButton(AlertDialog.BUTTON_POSITIVE), true)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.let { styleActionButton(it, false) }
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.let { styleActionButton(it, false) }
    }

    private fun styleSpinner(spinner: Spinner) {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        spinner.minimumHeight = dp(48)
        spinner.setPadding(dp(12), dp(6), dp(12), dp(6))
        spinner.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(getColor(R.color.surface))
            setStroke(dp(1), getColor(R.color.border))
        }
    }

    private fun styleFormField(field: EditText) {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        field.textSize = 14f
        field.setTextColor(getColor(R.color.text_main))
        field.setHintTextColor(getColor(R.color.text_secondary))
        field.setPadding(dp(14), dp(12), dp(14), dp(12))
        field.minHeight = dp(52)
        field.background = getDrawable(R.drawable.bg_form_field)
        field.backgroundTintList = null
        field.includeFontPadding = false
        field.setSelectAllOnFocus(false)
        field.isSaveEnabled = true
        field.contentDescription = field.hint
    }

    private fun label(s:String)=TextView(this).apply{text=s;textSize=13f;setTextColor(getColor(R.color.text_secondary));setPadding(0,8,0,2)}
    private fun money(n:Double)=String.format(Locale.US,"%,.0f",n)
    private fun nowIso()=SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(Date())
    private fun spinnerListener(action:()->Unit)=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(parent:AdapterView<*>?){};override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long)=action()}
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
}
