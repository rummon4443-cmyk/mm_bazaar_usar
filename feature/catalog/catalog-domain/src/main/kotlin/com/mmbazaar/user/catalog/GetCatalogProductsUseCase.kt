package com.mmbazaar.user.catalog

class GetCatalogProductsUseCase(
    private val repository: CatalogRepository
) {
    suspend operator fun invoke(query: CatalogQuery = CatalogQuery()): List<CatalogProduct> {
        val products = repository.getProducts()
        val rankedIds = if (query.text.isBlank()) null else repository.getRankedProductIds(query)
        return CatalogFilterPolicy.filterProducts(
            products = products,
            query = query.text,
            categoryId = query.categoryId,
            minPrice = query.minPrice,
            maxPrice = query.maxPrice,
            stockOnly = query.inStockOnly,
            sortMode = query.sortMode,
            rankedIds = rankedIds
        )
    }
}
