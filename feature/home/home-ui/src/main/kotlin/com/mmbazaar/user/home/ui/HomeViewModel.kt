package com.mmbazaar.user.home.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.home.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
data class HomeUiState(val loading:Boolean=false,val content:HomeContent?=null,val error:String?=null)
class HomeViewModel(private val getHome:GetHomeContentUseCase):ViewModel(){
 private val mutable=MutableStateFlow(HomeUiState(loading=true)); val state=mutable.asStateFlow()
 fun refresh(){viewModelScope.launch{mutable.value=HomeUiState(loading=true);runCatching{getHome()}.onSuccess{mutable.value=HomeUiState(content=it)}.onFailure{mutable.value=HomeUiState(error=it.message?: "হোম লোড হয়নি")}}}
}
