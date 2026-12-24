package com.mmbazaar.user.catalog

import java.text.Normalizer
import java.util.Locale

data class CatalogProduct(
    val id: String,
    val title: String,
    val brand: String,
    val description: String,
    val categoryId: String,
    val categoryName: String,
    val price: Double,
    val createdAt: String,
    val availableStock: Int,
    val imageUrl: String = "",
    val stock: Int = 0,
    val variantStock: Map<String, Int> = emptyMap(),
    val oldPrice: Double = 0.0,
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val imageGallery: List<String> = emptyList(),
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0
)

/** Pure customer-catalog search, filtering and ordering rules. */
object CatalogFilterPolicy {
    private val synonymGroups = listOf(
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

    fun searchTokens(raw: String): List<String> {
        val normalized = normalize(raw)
        if (normalized.isBlank()) return emptyList()
        val tokens = linkedSetOf(normalized)
        synonymGroups.forEach { group ->
            val normalizedGroup = group.map(::normalize)
            if (normalizedGroup.any {
                    it.contains(normalized) || (normalized.length >= 2 && normalized.contains(it))
                }) tokens.addAll(normalizedGroup)
        }
        return tokens.toList()
    }

    fun filterProducts(
        products: List<CatalogProduct>,
        query: String,
        categoryId: String,
        minPrice: Double,
        maxPrice: Double,
        stockOnly: Boolean,
        sortMode: String,
        rankedIds: List<String>? = null
    ): List<CatalogProduct> {
        val tokens = searchTokens(query)
        val byId = products.associateBy { it.id }
        val source = if (rankedIds != null) {
            rankedIds.mapNotNull(byId::get)
        } else {
            products.filter { product ->
                val haystack = normalize(
                    "${product.title} ${product.brand} ${product.description} ${product.categoryName} ${product.price}"
                )
                tokens.isEmpty() || tokens.any(haystack::contains)
            }
        }

        val filtered = source.filter { product ->
            (categoryId == "all" || product.categoryId == categoryId) &&
                product.price >= minPrice &&
                product.price <= maxPrice &&
                (!stockOnly || product.availableStock > 0)
        }.toMutableList()

        when (sortMode) {
            "price_asc" -> filtered.sortBy { it.price }
            "price_desc" -> filtered.sortByDescending { it.price }
            else -> if (rankedIds == null) filtered.sortByDescending { it.createdAt }
        }
        return filtered
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT).trim(), Normalizer.Form.NFC)
}
