package com.mmbazaar.user.home

data class HomeBanner(val id:String,val imageUrl:String,val title:String,val subtitle:String)
data class HomeProduct(val id:String,val title:String,val price:Double,val imageUrl:String,val categoryId:String?)
data class HomeContent(val banners:List<HomeBanner>,val featuredProducts:List<HomeProduct>,val categories:List<HomeCategory>)
data class HomeCategory(val id:String,val name:String,val imageUrl:String)
interface HomeRepository { suspend fun load():HomeContent }
class GetHomeContentUseCase(private val repository:HomeRepository) { suspend operator fun invoke()=repository.load() }
