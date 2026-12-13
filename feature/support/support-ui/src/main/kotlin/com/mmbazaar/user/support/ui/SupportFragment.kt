package com.mmbazaar.user.support.ui
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
class SupportFragment:Fragment(){
 private val vm:SupportViewModel by viewModels{(requireActivity() as SupportViewModelFactoryOwner).supportViewModelFactory()}
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  val root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(12,8,12,8)}
  val messages=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL};val scroll=ScrollView(requireContext()).apply{addView(messages)}
  val input=EditText(requireContext()).apply{hint="মেসেজ লিখুন"};val send=Button(requireContext()).apply{text="পাঠান"}
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));root.addView(input);root.addView(send)
  send.setOnClickListener{val message=input.text.toString();if(message.isNotBlank()){vm.send(message);input.text.clear()}}
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   messages.removeAllViews();state.error?.let{error->messages.addView(TextView(requireContext()).apply{text=error})}
   state.messages.forEach{message->messages.addView(TextView(requireContext()).apply{text=message.text;setPadding(8,10,8,10)})}
   send.isEnabled=!state.sending
  }}}
  vm.refresh();return root
 }
}
