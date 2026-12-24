package com.mmbazaar.user.catalog
class GetRankedProductIdsUseCase(private val repository:CatalogRepository) {
 suspend operator fun invoke(query:CatalogQuery):List<String>? = repository.getRankedProductIds(query)
}
