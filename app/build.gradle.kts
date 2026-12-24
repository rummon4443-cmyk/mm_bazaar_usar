plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.mmbazaar.user"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.mmbazaar.user"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "1.2.0"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { viewBinding = true }
}

dependencies {
    implementation(project(":core:core-network"))
    implementation(project(":core:core-model"))
    implementation(project(":core:core-datastore"))
    implementation(project(":feature:catalog:catalog-domain"))
    implementation(project(":feature:catalog:catalog-data"))
    implementation(project(":feature:catalog:catalog-ui"))
    implementation(project(":feature:product-details:product-details-domain"))
    implementation(project(":feature:product-details:product-details-data"))
    implementation(project(":feature:product-details:product-details-ui"))
    implementation(project(":feature:cart:cart-domain"))
    implementation(project(":feature:cart:cart-data"))
    implementation(project(":feature:cart:cart-ui"))
    implementation(project(":feature:wishlist:wishlist-domain"))
    implementation(project(":feature:wishlist:wishlist-data"))
    implementation(project(":feature:wishlist:wishlist-ui"))
    implementation(project(":feature:auth:auth-domain"))
    implementation(project(":feature:checkout:checkout-domain"))
    implementation(project(":feature:orders:orders-domain"))
    implementation(project(":feature:auth:auth-data"))
    implementation(project(":feature:auth:auth-ui"))
    implementation(project(":feature:home:home-domain"))
    implementation(project(":feature:account:account-domain"))
    implementation(project(":feature:reviews:reviews-domain"))
    implementation(project(":feature:notifications:notifications-domain"))
    implementation(project(":feature:support:support-domain"))
    implementation(project(":feature:home:home-data"))
    implementation(project(":feature:home:home-ui"))
    implementation(project(":feature:checkout:checkout-data"))
    implementation(project(":feature:checkout:checkout-ui"))
    implementation(project(":feature:orders:orders-data"))
    implementation(project(":feature:orders:orders-ui"))
    implementation(project(":feature:account:account-data"))
    implementation(project(":feature:account:account-ui"))
    implementation(project(":feature:reviews:reviews-data"))
    implementation(project(":feature:reviews:reviews-ui"))
    implementation(project(":feature:notifications:notifications-data"))
    implementation(project(":feature:notifications:notifications-ui"))
    implementation(project(":feature:support:support-data"))
    implementation(project(":feature:support:support-ui"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil:2.7.0")
}
