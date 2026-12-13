package com.mmbazaar.user.account.ui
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
class AccountFragment:Fragment(){
 private val vm:AccountViewModel by viewModels{(requireActivity() as AccountViewModelFactoryOwner).accountViewModelFactory()}
 private lateinit var name:EditText;private lateinit var phone:EditText;private lateinit var address:EditText;private lateinit var status:TextView;private lateinit var addresses:TextView
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  val root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(18,16,18,16)}
  name=EditText(requireContext()).apply{hint="নাম"};phone=EditText(requireContext()).apply{hint="মোবাইল";inputType=3};address=EditText(requireContext()).apply{hint="ঠিকানা";minLines=2}
  val save=Button(requireContext()).apply{text="প্রোফাইল সংরক্ষণ"};status=TextView(requireContext());addresses=TextView(requireContext())
  root.addView(name);root.addView(phone);root.addView(address);root.addView(save);root.addView(status);root.addView(addresses)
  save.setOnClickListener{vm.save(name.text.toString(),phone.text.toString(),address.text.toString())}
  return ScrollView(requireContext()).apply{addView(root)}
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   state.profile?.let{profile->if(!name.hasFocus())name.setText(profile.name);if(!phone.hasFocus())phone.setText(profile.phone);if(!address.hasFocus())address.setText(profile.address)}
   status.text=state.error?:if(state.loading)"লোড হচ্ছে…" else " "
   addresses.text=state.addresses.joinToString("\n"){saved->"ঠিকানা: "+saved.address}
  }}}
  vm.refresh()
 }
}
