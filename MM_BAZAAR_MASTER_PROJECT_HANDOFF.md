# MM Bazaar — Master Project Plan & Handoff

Last verified: 2026-12-02
Repository: https://github.com/rummon4443-cmyk/mm_bazaar_usar
Admin repository: https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel
Supabase project ref: xayxwilczioscmldqxxj (dashboard is private; do not assume access)

## 1. Product vision
Build MM Bazaar as a distinctive, world-class marketplace, not a Daraz clone. Daraz is a benchmark, not the design ceiling. Priorities: exceptional usability, premium visual identity, fast performance on low-end Android devices, trustworthy seller/product information, clear checkout, reliable order experience, and excellent Bangla/English support. Never promise market superiority as a proven fact; build and measure toward the ambition.

## 2. Non-negotiable user constraints
- User cannot spend money. Recommend only genuinely free tools/services/plans. Do not introduce paid APIs, hosting, plugins, subscriptions, or services.
- Preserve existing working Kotlin/business logic unless a specific bug fix is required and explained.
- Do NOT change Supabase database schema, tables, columns, RLS policies, RPCs, triggers, storage policies, or backend data without explicit permission. Current project task is UI/UX redesign only unless the user later authorizes otherwise.
- Keep GitHub Actions auto-run disabled. User App workflow must remain `workflow_dispatch` only. Never add `push`, `pull_request`, schedule, release, tag, or other automatic triggers. User explicitly wants manual execution only.
- Do not request ZIP uploads for source already accessible through GitHub. Inspect the repositories directly when possible.
- Never request or expose Supabase service-role keys, secret keys, management tokens, database passwords, or user access/refresh tokens.

## 3. Repository and access status
- User App: `rummon4443-cmyk/mm_bazaar_usar`, default branch `main`.
- Admin Panel: `rummon4443-cmyk/MM-Bazaar-Admin-Panel`.
- GitHub read access was verified. GitHub write operations are NOT currently available: attempting to create branch `mm-bazaar-redesign` returned HTTP 403 `Resource not accessible by integration`. Do not claim any changes have been pushed or committed. Work can be prepared as downloadable patches/files until write access is available.
- Current User App main HEAD observed 2026-12-02: `9ba874f92807353475166678d02c1f3003a331dc`.
- User App build workflow: `.github/workflows/build_apk.yml`, trigger is only `workflow_dispatch`; builds `:app:assembleDebug`, uploads debug APK artifact. Preserve this manual-only trigger.
- Android app: namespace/applicationId `com.mmbazaar.user`; compile/target SDK 35, min SDK 24; Kotlin/JVM 17; versionName 1.2.0, versionCode 4; ViewBinding enabled. Dependencies include Material, RecyclerView, ConstraintLayout, Coroutines, OkHttp, Coil.

## 4. Current source structure verified
- `app/src/main/java/com/mmbazaar/user/ui/MainActivity.kt` (large main activity, ~115 KB at verified HEAD)
- `app/src/main/java/com/mmbazaar/user/ui/ProductAdapter.kt`
- `app/src/main/java/com/mmbazaar/user/ui/CategoryAdapter.kt`
- `app/src/main/java/com/mmbazaar/user/ui/StoreRealtime.kt`
- `app/src/main/java/com/mmbazaar/user/data/Supabase.kt`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/item_product.xml`
- `app/src/main/res/layout/item_category.xml`
- `app/src/main/res/values/colors.xml`, `themes.xml`, and `values-night/colors.xml`
- `app/src/main/AndroidManifest.xml`

## 5. Verified current visual baseline
- Existing theme is `Theme.MMBazaarUser`, parent `Theme.Material3.DayNight.NoActionBar`.
- Existing palette already uses emerald/forest green and warm amber/gold accents. Do not blindly overwrite these files or assume a previous sample ZIP is a safe patch; compare exact IDs, styles, and references first.
- `activity_main.xml` already contains numerous view IDs used by `MainActivity.kt`. Every UI change must preserve IDs and view types expected by Kotlin unless Kotlin is deliberately and safely updated.
- Existing app includes a logo resource `@drawable/mm_logo`.

## 6. Known existing features from prior code audit (re-verify before editing)
Products/categories, Bangla/English search, voice search, banners/offers/flash sale, product details/variants, cart/wishlist, coupons, delivery/tax, COD and bKash/Nagad display with TrxID capture, wallet preview, WhatsApp checkout, authentication/password reset/profile, orders/guest phone tracking/cancel, chat, reviews/admin replies, dark mode/recently viewed, Supabase Realtime.

## 7. Known gaps / risks from prior audit (re-verify against current HEAD)
- Order cancellation path previously appeared to call `cancel_guest_order_with_token` for all orders; authenticated users should use the authenticated cancellation path (previously identified as `cancel_order_atomic`) and guests their guest RPC. Do not modify until current code and RPC contracts are rechecked; no database changes.
- FCM background push notification service was not found in prior audit.
- TrxID capture is not proof of actual payment gateway verification.
- No live courier API tracking integration was found; UI previously displayed courier service and tracking ID only.
- No complete return/refund flow was found in User App at prior audit.
- APK build, device testing, accessibility testing, performance profiling, and security/RLS verification were not completed.

## 8. Design and delivery roadmap
### Phase 0 — Baseline audit and safety map (do first)
1. Re-fetch current main HEAD and recursive tree.
2. Read all layout XML files and relevant Kotlin binding/setup code.
3. Build an ID map: XML view ID -> Kotlin references/listeners/adapters.
4. Record theme, dimensions, drawables, strings, dependencies, manifest, and min/target SDK.
5. Identify actual screens/dialogs/bottom sheets and navigation routes from MainActivity.
6. Separate UI-only changes from logic/backend changes. Do not touch Supabase.
7. Produce a compatibility checklist before any resource replacement.

### Phase 1 — Design system
Create a consistent, distinctive MM Bazaar visual language: refined emerald/forest foundation, warm amber accent used sparingly, clear typography, accessible contrast, consistent spacing/radii/elevation, high-quality icons, light/dark parity, pressed/disabled/focus states, skeleton/loading/empty/error states. Avoid emoji as primary navigation icons. Ensure Bengali glyph rendering and compact low-end-device layouts.

### Phase 2 — Home and discovery
Redesign home header, location/delivery context only if already supported, search and suggestions, hero campaign area, categories, flash sale, curated collections, product cards, recently viewed, recommendation sections. Use existing data sources only; no invented backend fields.

### Phase 3 — Shopping journey
Product listing, filters/sort, product detail/gallery/variants, wishlist, cart, coupon summary, address selection, checkout, payment instructions, order confirmation. Preserve existing business rules and data mapping.

### Phase 4 — Account and post-purchase
Profile, addresses, order list/detail, cancellation, tracking, reviews, chat/support, notification screens, return/refund UI only where backend capability exists. Clearly label unsupported capabilities; do not fake live tracking/payment verification.

### Phase 5 — Quality and release
XML/resource validation, Kotlin compile, Gradle debug build via manual workflow only, install/device smoke tests, dark-mode and Bangla checks, accessibility, slow-network and low-memory checks, crash/log review. No claim of successful build/testing until actually run and verified.

## 9. Required working method
- Work in small, reviewable phases. Before changing a file, fetch its latest content and SHA.
- Preserve stable resource IDs and view contracts. Avoid giant rewrites of `MainActivity.kt`.
- Prefer additive styles/drawables and targeted layout changes; update Kotlin only when required and keep behavior equivalent.
- Do not commit untested or speculative code. Keep a changelog of exact paths and rationale.
- After each phase, report: files changed, behavior preserved, tests actually run, test results, known limitations, and next exact task.
- If GitHub write access remains unavailable, create downloadable patch/archive files and state clearly that nothing was pushed.

## 10. Current progress snapshot
- Product vision and constraints agreed with user.
- Repository tree and key visual files rechecked on 2026-12-02.
- Existing theme and main layout already exist in the repo; prior sample UI ZIP must not be applied blindly.
- No repository files changed in this session. Branch creation was rejected with HTTP 403.
- First actual engineering task: complete Phase 0 baseline audit and produce the view-ID/Kotlin binding map before making UI changes.

## 11. New-chat continuation instructions
When continuing this project in a new ChatGPT chat:
1. Search the user's Library for `MM_BAZAAR_MASTER_PROJECT_HANDOFF.md` and read it first.
2. Read the current User App GitHub `main` branch and compare it with the HEAD recorded here; the repository is the source of truth for code.
3. Respect every non-negotiable constraint in section 2.
4. Continue from section 10's exact next task, updating this handoff document after meaningful progress.
5. Do not ask the user to repeat project background or re-upload the public GitHub source.
6. If the handoff file is not available, retrieve the repositories and ask only for genuinely missing access or authorization; never guess what changed.

## 12. Phase 0 audit findings added 2026-12-02
### Main screen view-binding contract
`MainActivity.kt` uses `ActivityMainBinding` (local variable `b`). The current `activity_main.xml` contains 37 IDs. Every actual view property referenced from MainActivity was matched to an XML ID; the only regex false positives were `root` and `isInitialized` (not view IDs). Preserve all these IDs and their widget types when redesigning:
`tvStoreName`, `tvStoreTagline`, `tvHeaderChat`, `tvHeaderWhatsApp`, `tvHeaderCart`, `btnScrollTop`, `tvTheme`, `tvAccount`, `etSearch`, `tvSearchClear`, `tvVoiceSearch`, `searchHistoryContainer`, `tvNotice`, `swipeRefresh`, `mainScroll`, `bannerFrame`, `ivBanner`, `tvBanner`, `bannerDots`, `flashSection`, `tvFlashCountdown`, `rvFlash`, `rvCategories`, `offerContainer`, `recentSection`, `recentContainer`, `tvProductHeading`, `tvProductCount`, `btnFilter`, `rvProducts`, `btnLoadMore`, `tvEmpty`, `navHome`, `navCatalog`, `navCart`, `navWishlist`, `navProfile`.

### Product card view-binding contract
`ProductAdapter.kt` uses `ItemProductBinding`; preserve these IDs and widget types:
`ivProduct`, `tvWish`, `tvFlash`, `tvDiscount`, `tvBrand`, `tvTitle`, `tvRating`, `tvPrice`, `tvOldPrice`, `tvStock`, `tvLowStock`, `btnAdd`, `btnBuyNow`.
The adapter uses these views for image loading, title/brand, prices, discount/flash badges, stock/rating, wishlist, add-to-cart, and buy-now interactions. Do not rename or remove them.

### Category card view-binding contract
`CategoryAdapter.kt` uses `ItemCategoryBinding`; preserve:
`ivCategory`, `tvCategory`.

### Confirmed navigation behavior
Home resets category filter and refreshes products; Catalog opens category page; Wishlist respects the admin feature toggle; Cart opens cart; Profile opens profile. Header cart, theme, search, notice marquee, banners and flash-sale UI are bound to existing behavior. UI work must not replace these with inert visual mockups.

### UI implementation implications
- The main layout is a single activity screen with a header, search/history row, configurable marquee notice, swipe-refresh scroll content, banner, flash sale, category carousel, offers, recently viewed section, product grid, and five-item bottom navigation.
- Existing product and category cards are RecyclerView item layouts and are inflated through generated ViewBinding classes.
- Product and category adapters use Coil for image loading and existing JSON keys. Do not invent backend fields or alter the data contract for visual polish.
- `AndroidManifest.xml` currently has `allowBackup=false` and `usesCleartextTraffic=false`; preserve those security settings.
- Current build workflow remains manual-only as recorded above.

## 13. Exact next engineering task
Prepare a first UI-only patch for the home screen and product/category cards using the verified view-binding contract. Before packaging it, compare every edited resource against current `main`, run XML parsing and resource-reference checks locally, and report that Android compilation/device testing has not been run if no build environment is available. Do not change Kotlin logic or Supabase files in this first patch.

## 14. MainActivity screen/flow inventory extracted from current source
The following existing flows are implemented as methods in `MainActivity.kt` and should be treated as part of the redesign scope. Verify exact presentation and navigation before editing each:
- Store/bootstrap: `loadStore`, `mergeRemoteConfig`, `applyAdminVisibility`, `startRealtime`, `refreshUserData`.
- Home/discovery: `renderOffers`, `renderRecentlyViewed`, `renderSearchHistory`, `smartSearchTokens`, `applyFilter`, `showNextProductPage`, `showFilters`, `filterCategory`, `showCategoryPage`, `showCurrentBanner`, `showImageZoom`, `handleDeepLink`, `openProductById`.
- Product/cart: `showProduct`, `refreshStock`, `hasVariantStock`, `availableStock`, `addLine`, `quickAdd`, `buyNow`, `toggleWish`, `showWishlist`, `showCart`, `updateCheckoutAvailability`.
- Checkout/payment: `showCheckout`, `updateSummary`, `subtotal`, `couponDiscount`, `totals`, `placeOrder`, `openWhatsApp`.
- Orders: `showOrders`, `trackByPhone`.
- Account/auth: `showProfile`, `editProfile`, `showAuth`, `doAuth`.
- Reviews/support: `openReview`, `openChat`, `loadChat`, `refreshChatBadge`, `notifyLatestIncomingChatMessage`.
- Utility/policy: `openExternal`, `callHelpline`, `showPolicy`, `shareProduct`, `toast`, local preferences and cart persistence helpers.

Do not treat method names as proof that every backend capability is complete. In particular, live courier status, real gateway verification, FCM delivery, and refund settlement must be separately verified before their UI claims are changed.
