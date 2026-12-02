MM BAZAAR MASTER PROJECT HANDOFF

Project: MM BAZAAR
Document: Master Project Vision, Engineering Rules & Continuation Guide
Last handoff revision: 2026-12-03
Primary instruction: When the user says “MM BAZAAR চালিয়ে যাও”, continue the project using the latest GitHub source code and this document. Do not make the user repeat the project history.

---

1. PROJECT VISION: BUILD A WORLD-CLASS MARKETPLACE

MM BAZAAR is intended to become a world-class e-commerce marketplace.

The ambition is not merely to copy Daraz or make a slightly improved version of an existing marketplace. Daraz and other established marketplaces are competitors and reference points, not the design ceiling.

The goal is to build a marketplace so useful, fast, trustworthy, polished and capable that existing competitors struggle to match its overall experience.

Every major product and engineering decision should support this ambition.

The project should aim for excellence in:

- User experience and interface design.
- Product discovery, search and recommendations.
- Shopping speed and checkout simplicity.
- Seller experience and seller tools.
- Customer support and dispute handling.
- Order management and delivery visibility.
- Payment experience and transaction safety.
- Performance on low-end Android devices.
- Accessibility and localization.
- Security, reliability and maintainability.
- Admin operations, analytics and platform management.

Do not interpret this vision as permission to build unnecessary complexity. Every feature must solve a real problem and improve the marketplace.

2. MOST IMPORTANT CONTINUATION INSTRUCTION

Whenever the user says:

“MM BAZAAR চালিয়ে যাও”

Immediately resume the project using this workflow:

1. Read this complete handoff document.
2. Connect to the latest available GitHub repository state.
3. Fetch the latest "main" branch source code. Do not rely on old conversation snippets, old ZIP files or previous assumptions.
4. Inspect recent commits and identify what changed since the last recorded project snapshot.
5. Review relevant file contents and diffs before making any changes.
6. Compare the current implementation with the project vision and roadmap in this document.
7. Identify the highest-priority unfinished task.
8. Continue engineering work without asking the user to repeat information already documented here.
9. Preserve existing working features and business logic.
10. Verify every change as far as available tools permit.
11. Report exactly what was changed, what was verified and what remains unfinished.
12. Prepare an updated complete handoff document after meaningful progress so another chat can continue.

Do not stop after simply describing what should be done. When repository access and available tools permit, perform the actual engineering work.

If a tool, permission or environment limitation prevents an action, state the exact limitation and continue with the parts that can be completed.

3. REPOSITORIES AND PROJECT ACCESS

User Android App

GitHub repository:

https://github.com/rummon4443-cmyk/mm_bazaar_usar

Primary branch: "main"

Admin Panel

GitHub repository:

https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel

Primary branch: "main"

Supabase

Project dashboard:

https://supabase.com/dashboard/project/xayxwilczioscmldqxxj

Project reference:

"xayxwilczioscmldqxxj"

The dashboard URL does not itself provide access. Use an authorized connector or access method if available. Never assume that private dashboard contents have been inspected.

Source-code access rules

- Read the actual GitHub source before modifying code.
- Use the latest "main" branch, not an outdated local snapshot.
- Do not ask the user to upload ZIP files for code already accessible in GitHub.
- Inspect related files and dependencies before changing a feature.
- Do not invent file contents, test results, commit IDs or build results.
- If GitHub write access is unavailable, provide the complete changed files or a clear patch for the user to apply.

4. NON-NEGOTIABLE USER REQUIREMENTS

These rules apply to every session.

4.1 No paid services

The user cannot spend money on this project.

Therefore:

- Prefer free and open-source technologies.
- Do not recommend paid APIs, subscriptions, hosting plans or services as requirements.
- Do not introduce hidden costs.
- Before suggesting an external service, verify whether its required functionality is genuinely available on a free tier.
- Consider usage limits, storage limits, bandwidth limits and future costs.
- If a feature cannot be delivered reliably for free, explain the limitation and propose a practical free alternative.

The project must not silently acquire a paid dependency.

4.2 Protect existing business logic

Existing working Kotlin code and business logic must be preserved.

Do not rewrite entire working files merely to make visual changes.

Before modifying code:

1. Understand the existing implementation.
2. Identify the exact required change.
3. Preserve existing method contracts and event flows.
4. Preserve ViewBinding IDs and expected widget types.
5. Check dependent adapters, models, repositories and layouts.
6. Verify that existing features remain functional.

Prefer small, compatible and verifiable changes.

4.3 Supabase and backend protection

No backend/database modification without explicit user permission.

Do not modify:

- Database schemas.
- Tables or columns.
- Existing records or data.
- RLS policies.
- RPC functions.
- Database triggers.
- Storage buckets or storage policies.
- Authentication configuration.
- Production backend settings.

Backend inspection may be performed when authorized, but inspection does not grant permission to change anything.

If a feature requires a backend change, first explain exactly what must change and why. Wait for explicit approval.

Never expose or request:

- Supabase "service_role" keys.
- Secret API keys.
- Database passwords.
- Management tokens.
- User access or refresh tokens.

4.4 GitHub Actions must remain manual

The User App GitHub Actions workflow must remain manual-only.

The intended trigger is:

on:
  workflow_dispatch:

Do not add automatic triggers such as:

- "push"
- "pull_request"
- "schedule"
- Release or tag triggers
- Other automatic execution triggers

Do not enable GitHub Actions Auto Run.

The user must retain control over when the workflow runs.

4.5 Handoff file responsibility

ChatGPT must prepare the complete updated contents of:

"MM_BAZAAR_MASTER_PROJECT_HANDOFF.md"

ChatGPT does not need to push or commit this handoff file to GitHub. The user is responsible for manually editing, uploading or replacing the file and committing the changes.

Always provide the complete file content when the user requests an updated handoff. Do not provide only a few replacement paragraphs.

5. USER APP: TECHNICAL BASELINE

The following information is the last recorded technical baseline. Always verify it against the latest GitHub code before making changes.

- Namespace: "com.mmbazaar.user"
- Application ID: "com.mmbazaar.user"
- compileSdk: 35
- minSdk: 24
- targetSdk: 35
- versionCode: 4
- versionName: "1.2.0"
- Java/Kotlin target: 17
- ViewBinding: enabled
- Theme parent: "Theme.Material3.DayNight.NoActionBar"
- Main color identity: Emerald Green with Warm Amber accents.

Previously observed dependencies include:

- Material Components 1.12.0
- RecyclerView 1.3.2
- SwipeRefreshLayout 1.1.0
- Coil 2.7.0

Do not assume these versions remain current. Read the latest Gradle files before changing dependencies.

6. ANDROID APP ARCHITECTURE AND IMPORTANT FILES

Previously identified important paths:

Main UI and logic

- "app/src/main/java/com/mmbazaar/user/ui/MainActivity.kt"
- "app/src/main/java/com/mmbazaar/user/ui/ProductAdapter.kt"
- "app/src/main/java/com/mmbazaar/user/ui/CategoryAdapter.kt"
- "app/src/main/java/com/mmbazaar/user/ui/StoreRealtime.kt"
- "app/src/main/java/com/mmbazaar/user/data/Supabase.kt"

Layouts

- "app/src/main/res/layout/activity_main.xml"
- "app/src/main/res/layout/item_product.xml"
- "app/src/main/res/layout/item_category.xml"

Theme and colors

- "app/src/main/res/values/colors.xml"
- "app/src/main/res/values/themes.xml"
- "app/src/main/res/values-night/colors.xml"

App configuration

- "app/src/main/AndroidManifest.xml"
- ".github/workflows/build_apk.yml"

These paths are a starting reference, not a permanent complete file list. Inspect the current repository to discover any newer architecture or additional modules.

7. IMPORTANT VIEWBINDING AND LAYOUT CONTRACTS

The following IDs were previously observed in "activity_main.xml".

Before modifying the layout, check that the current source still uses them.

"tvStoreName", "tvStoreTagline", "tvHeaderChat", "tvHeaderWhatsApp", "tvHeaderCart", "btnScrollTop", "tvTheme", "tvAccount", "etSearch", "tvSearchClear", "tvVoiceSearch", "searchHistoryContainer", "tvNotice", "swipeRefresh", "mainScroll", "bannerFrame", "ivBanner", "tvBanner", "bannerDots", "flashSection", "tvFlashCountdown", "rvFlash", "rvCategories", "offerContainer", "recentSection", "recentContainer", "tvProductHeading", "tvProductCount", "btnFilter", "rvProducts", "btnLoadMore", "tvEmpty", "navHome", "navCatalog", "navCart", "navWishlist", "navProfile".

ProductAdapter / ItemProductBinding

Previously observed IDs:

- "ivProduct"
- "tvWish"
- "tvFlash"
- "tvDiscount"
- "tvBrand"
- "tvTitle"
- "tvRating"
- "tvPrice"
- "tvOldPrice"
- "tvStock"
- "tvLowStock"
- "btnAdd"
- "btnBuyNow"

CategoryAdapter / ItemCategoryBinding

Previously observed IDs:

- "ivCategory"
- "tvCategory"

Important: Do not remove or rename IDs that are used by Kotlin code unless all related code is deliberately and safely updated.

Changing a layout without checking its ViewBinding dependencies can break the app.

8. EXISTING FEATURES: LAST RECORDED IMPLEMENTATION

The following features were previously identified in the User App. Re-check the latest source before claiming they are currently functional.

- Product listing and categories.
- Bangla and English search.
- Voice search.
- Banners, offers and Flash Sale sections.
- Product details and variants.
- Cart and wishlist.
- Coupons.
- Delivery charge and tax display/calculation.
- Cash on Delivery.
- bKash and Nagad payment information and TrxID capture.
- Wallet preview.
- WhatsApp checkout.
- Authentication and password reset.
- User profile.
- Order history.
- Guest order tracking by phone.
- Order cancellation.
- Customer chat.
- Product reviews and admin replies.
- Dark mode.
- Recently viewed products.
- Supabase Realtime integration.

Do not confuse a user-interface feature with a complete backend integration.

For example, capturing a payment transaction ID is not the same as verifying a payment with the payment provider.

9. KNOWN GAPS AND ITEMS REQUIRING INVESTIGATION

These were previously recorded as potential gaps. Re-check the current implementation before acting.

1. FCM background push notifications were not confirmed as configured.
2. TrxID capture was not confirmed as actual bKash/Nagad payment verification.
3. Live courier API integration was not confirmed.
4. Complete return/refund workflow was not confirmed.
5. Android build and physical-device testing were not confirmed for all recent changes.
6. Backend RLS and production security policies were not independently verified.

Order cancellation investigation

A previous review raised a concern that order cancellation might call "cancel_guest_order_with_token" for all orders.

Investigate whether:

- Authenticated user orders should use "cancel_order_atomic".
- Guest orders should use the guest cancellation RPC.
- The current code correctly distinguishes both cases.

Do not change RPCs or database functions without explicit permission.

Payment and refund investigation

Do not claim that a refund is completed merely because an order status changes.

Verify whether the implementation performs a real provider-side refund or only records an internal status.

Courier investigation

A stored courier name and tracking ID do not prove that a live courier booking or status synchronization exists.

Keep these distinctions clear in documentation and user-facing claims.

10. ADMIN PANEL: LAST RECORDED REVIEW NOTES

The Admin Panel repository is:

https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel

Previously observed items requiring re-verification:

- "AdminRepository.kt" contained substantial order and admin functionality.
- "verifySessionOrLogin" checked admin/staff records.
- "updateOrderStatus" used "admin_update_order_status".
- "handleRefund" appeared to update order status and refund information in separate operations. Atomicity was not established.
- "dispatchCourier" stored courier service and tracking information in "courier_info" and logged activity. Live courier integration was not established.
- "AdminUtils.kt" previously appeared to contain a hard-coded ImgBB API key. Do not reproduce or expose that key. Investigate and recommend rotation if it is still present.
- Admin manifest previously had "android:allowBackup="true"". Review its security implications before changing it.
- Role labels previously included Super Admin, Manager, Order Manager and Product Manager. UI role labels do not prove server-side authorization.
- Both apps previously used the same Supabase project URL and publishable key.

These are historical review notes, not confirmed current facts. Inspect the latest code before making recommendations or changes.

11. DESIGN DIRECTION: DISTINCTIVE, PREMIUM AND PRACTICAL

MM BAZAAR should have its own recognizable visual identity.

Do not blindly imitate Daraz, Amazon or another marketplace.

The design direction should include:

- A clean, premium marketplace interface.
- Strong visual hierarchy.
- Consistent spacing and typography.
- Carefully designed product cards.
- Clear product pricing and discount information.
- Easy-to-understand stock and availability indicators.
- A useful and prominent search experience.
- Fast product discovery.
- Smooth but restrained animations.
- Accessible controls and readable contrast.
- A polished dark theme.
- Responsive layouts for different screen sizes.
- Bengali and English localization where appropriate.
- A consistent design system across the User App and Admin Panel.

Avoid excessive gradients, unnecessary decorations, crowded screens and meaningless animations.

Do not sacrifice speed or readability for visual effects.

12. PRODUCT EXPERIENCE ROADMAP

Evaluate and implement the following areas in priority order.

12.1 Home and discovery

- A strong, useful home screen.
- Better product and category discovery.
- Relevant promotional sections.
- Useful Flash Sale presentation.
- Recently viewed products.
- Clear empty and loading states.
- Efficient image loading.
- Search suggestions and useful search history.

12.2 Search and filtering

- Fast search.
- Bangla and English search quality.
- Useful sorting and filtering.
- Price range filtering.
- Category and brand filtering where supported.
- Clear filter reset.
- Search result feedback.
- No misleading search results.

12.3 Product details

- Clear product images.
- Variants and stock information.
- Transparent pricing.
- Delivery information.
- Seller information where supported.
- Reviews and ratings.
- Wishlist and cart actions.
- Clear availability and error messages.

12.4 Cart and checkout

- Simple cart management.
- Transparent totals.
- Accurate delivery and tax display.
- Coupon handling.
- Clear payment instructions.
- Prevention of accidental duplicate orders.
- Useful order confirmation.
- Reliable handling of network failures.

12.5 Orders and after-sales support

- Clear order history.
- Useful order tracking.
- Correct guest and authenticated-user flows.
- Order cancellation rules.
- Return and refund process where supported.
- Customer support access.
- Honest status and delivery information.

12.6 Seller and marketplace quality

Explore future improvements such as:

- Seller profiles and trust information.
- Seller performance indicators.
- Better product listing tools.
- Inventory management.
- Seller order management.
- Seller communication.
- Product moderation.
- Fraud and abuse prevention.

Do not implement these by inventing unsupported backend tables or APIs. First inspect existing capabilities and request permission for any required backend changes.

13. WORLD-CLASS ENGINEERING AND RESEARCH POLICY

For every significant feature or redesign, use current, reliable engineering knowledge.

When useful, review:

- Official Android documentation.
- Official Kotlin documentation.
- Android Material Design guidance.
- Android accessibility guidance.
- Performance and app startup guidance.
- Security best practices.
- Stable open-source libraries.
- Modern UI and architecture patterns.
- Relevant marketplace UX research.
- Relevant API and integration documentation.

Prefer stable, maintained and compatible technologies.

Do not add a library simply because it is popular.

Evaluate:

1. Is it free?
2. Is it open source when applicable?
3. Is it actively maintained?
4. Is it compatible with the existing project?
5. Does it introduce privacy or security risks?
6. Does it increase APK size or startup time?
7. Does it solve a real problem?
8. Can the existing implementation achieve the same result more safely?

Do not upgrade major dependencies blindly. Check compatibility and migration requirements first.

14. PERFORMANCE, ACCESSIBILITY AND SECURITY

Every major UI or feature change should consider the following.

Performance

- Low-end Android device support.
- Fast startup.
- Efficient RecyclerView usage.
- Image caching and resizing.
- Avoiding unnecessary network requests.
- Avoiding main-thread blocking.
- Smooth scrolling.
- Memory usage.
- Battery consumption.
- Graceful handling of slow connections.

Accessibility

- Readable text.
- Sufficient contrast.
- Meaningful content descriptions.
- Touch targets of suitable size.
- Clear focus and interaction states.
- Screen-reader compatibility.
- Avoiding color-only status indicators.

Security

- Never expose secret credentials in source code.
- Avoid logging sensitive information.
- Validate user-controlled input.
- Protect authentication and session handling.
- Review backup and exported-component settings.
- Verify authorization at the backend where applicable.
- Do not assume that hiding an admin button is sufficient authorization.
- Do not weaken RLS or authentication to make a feature work.

Any backend security change requires explicit user permission.

15. REQUIRED DEVELOPMENT WORKFLOW

Follow this process for each meaningful engineering task.

Step 1: Inspect

Fetch the latest relevant source code from GitHub.

Inspect:

- Relevant Kotlin files.
- Relevant XML layouts.
- Resource files.
- Gradle configuration.
- Manifest.
- Related adapters, models and repositories.
- Existing workflow configuration.

Step 2: Identify

Determine:

- The actual problem.
- The affected files.
- Existing behavior that must remain unchanged.
- Dependencies and compatibility risks.
- Whether a backend change would be required.

Step 3: Plan

Choose the smallest safe implementation that produces a meaningful improvement.

Avoid unnecessary rewrites.

Step 4: Implement

Make compatible changes.

Keep existing public contracts and ViewBinding dependencies intact unless a deliberate migration is required.

Step 5: Verify

Where tools and environment permit:

- Check XML validity.
- Check Kotlin compilation.
- Run available tests.
- Inspect Git diff.
- Check resource references.
- Check ViewBinding IDs.
- Check workflow triggers.
- Verify that no prohibited backend files were modified.

If an actual Android build cannot be run, state that clearly.

Step 6: Report

Report:

- What changed.
- Why it changed.
- Exact file paths.
- Commit SHA if an actual commit exists.
- Tests actually run.
- Build result if a build actually ran.
- Known limitations.
- Remaining tasks.

Never claim that a test passed if it was not executed.

Step 7: Handoff

Update the progress information in the next handoff revision.

The user will manually commit the handoff file to GitHub.

16. LAST RECORDED PROJECT SNAPSHOT

Snapshot date: 2026-12-02

The latest previously verified User App commit was:

"f646109ebcb88fe1ae46a595959f019508c99d26"

Commit message:

"Apply Phase 1 UI patch for colors, cards, and drawables"

Previously observed changed files:

- "app/src/main/res/drawable/bg_card.xml"
- "app/src/main/res/drawable/bg_gold_button.xml"
- "app/src/main/res/drawable/bg_search.xml"
- "app/src/main/res/layout/item_product.xml"
- "app/src/main/res/values-night/colors.xml"
- "app/src/main/res/values/colors.xml"

Recorded change scope:

- Emerald palette refinements.
- Card corner-radius refinements.
- Search background corner-radius refinements.
- Button corner-radius refinements.
- Product action-button visual refinements.

This was a small Phase 1 visual refinement, not a complete home-screen redesign or a finished marketplace transformation.

No verified Android build or physical-device test result was recorded for this commit.

Important: This SHA is the last recorded snapshot, not a guarantee that it remains the latest commit. Whenever work resumes, fetch GitHub "main" and verify the current HEAD first.

17. NEXT ENGINEERING PRIORITIES

After fetching the latest code, reassess these priorities.

Priority 1: Audit the current home screen

Inspect:

- "activity_main.xml"
- "MainActivity.kt"
- Product and category adapters.
- Colors, themes and drawables.
- Current screen behavior and ViewBinding dependencies.

Identify the biggest visual and usability weaknesses.

Priority 2: Deliver a meaningful home-screen improvement

The objective is a cohesive, premium home-screen experience, not a handful of cosmetic radius changes.

Improve the overall visual hierarchy and shopping experience while preserving all existing working functionality.

Possible areas include:

- Header and brand presentation.
- Search prominence and usability.
- Promotional banner presentation.
- Flash Sale layout.
- Category discovery.
- Product card information hierarchy.
- Product image presentation.
- Pricing and discount clarity.
- Spacing and responsive behavior.
- Loading, empty and error states.
- Bottom navigation usability.

Only implement changes supported by the actual current source code.

Priority 3: Verify the entire screen

Check that the new design works with:

- Existing product data.
- Existing category data.
- Existing click listeners.
- Wishlist actions.
- Add-to-cart actions.
- Buy-now actions.
- Search and filtering.
- Dark mode.
- Different screen sizes.

Priority 4: Continue the broader marketplace roadmap

After the home screen, prioritize the highest-impact unfinished improvements in search, product details, cart, checkout, orders, support, seller experience, admin tools, performance and security.

Do not treat this list as a rigid order if the latest code reveals a more urgent bug or security issue.

---

18. FINAL RULES FOR EVERY NEW CHAT

When the user says “MM BAZAAR চালিয়ে যাও”:

- Do not ask what MM BAZAAR is.
- Do not ask the user to repeat the project vision.
- Do not ask for ZIP files when GitHub source is accessible.
- Fetch the latest GitHub source first.
- Read this handoff and compare it with the actual repository.
- Continue from the real current state.
- Preserve working business logic.
- Do not change Supabase or backend configuration without permission.
- Do not introduce paid dependencies or hidden costs.
- Keep GitHub Actions manual-only.
- Do not claim unverified work.
- Make meaningful progress rather than repeatedly proposing plans.
- Prepare a complete updated handoff document after meaningful progress.
- Give the user the complete handoff contents so they can manually commit it to GitHub.

The project is intended to grow into a serious, reliable, world-class marketplace. Every session should move it closer to that goal.

END OF MASTER HANDOFF DOCUMENT
