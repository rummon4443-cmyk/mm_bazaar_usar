package com.mmbazaar.user.home.ui
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
class HomeFragment:Fragment(){
 private val vm:HomeViewModel by viewModels { (requireActivity() as HomeViewModelFactoryOwner).homeViewModelFactory() }
 private lateinit var progress:ProgressBar
 private lateinit var content:LinearLayout
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View {
  val root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(20,16,20,16)}
  progress=ProgressBar(requireContext());root.addView(progress)
  content=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL};root.addView(content)
  return root
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch { viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   progress.visibility=if(state.loading)View.VISIBLE else View.GONE;content.removeAllViews()
   state.error?.let{content.addView(TextView(requireContext()).apply{text=it})}
   state.content?.let{data->
    content.addView(TextView(requireContext()).apply{text="ক্যাটাগরি";textSize=18f})
    data.categories.forEach{category->content.addView(TextView(requireContext()).apply{text=category.name;setPadding(4,8,4,8)})}
    content.addView(TextView(requireContext()).apply{text="নতুন ও জনপ্রিয় পণ্য";textSize=18f;setPadding(0,18,0,6)})
    data.featuredProducts.forEach{product->content.addView(TextView(requireContext()).apply{text=product.title+"  •  ৳ "+product.price;setPadding(4,10,4,10)})}
   }
  }}}
  vm.refresh()
 }
}
