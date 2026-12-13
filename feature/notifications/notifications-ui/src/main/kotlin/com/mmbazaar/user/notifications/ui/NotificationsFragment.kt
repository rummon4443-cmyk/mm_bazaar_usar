package com.mmbazaar.user.notifications.ui
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
class NotificationsFragment:Fragment(){
 private val vm:NotificationsViewModel by viewModels{(requireActivity() as NotificationsViewModelFactoryOwner).notificationsViewModelFactory()}
 private lateinit var root:LinearLayout
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(16,12,16,12)}
  return ScrollView(requireContext()).apply{addView(root)}
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   root.removeAllViews();if(state.loading)root.addView(TextView(requireContext()).apply{text="লোড হচ্ছে…"})
   state.error?.let{message->root.addView(TextView(requireContext()).apply{text=message})}
   state.items.forEach{item->root.addView(TextView(requireContext()).apply{text=(if(item.isRead)"✓  " else "●  ")+item.title+"\n"+item.message+"\n"+item.createdAt;setPadding(8,12,8,12);setOnClickListener{vm.markAsRead(item.id)}})}
  }}}
  vm.refresh()
 }
}
