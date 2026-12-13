package com.mmbazaar.user.auth.ui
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
class AuthFragment:Fragment(){
 private val vm:AuthViewModel by viewModels{(requireActivity() as AuthViewModelFactoryOwner).authViewModelFactory()}
 private lateinit var name:EditText;private lateinit var phone:EditText;private lateinit var email:EditText;private lateinit var password:EditText;private lateinit var submit:Button;private lateinit var switch:Button;private lateinit var status:TextView;private var signup=false;private var deliveredUserId:String?=null
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  val root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(20,18,20,18)}
  name=EditText(requireContext()).apply{hint="নাম";visibility=View.GONE}
  phone=EditText(requireContext()).apply{hint="মোবাইল";inputType=3;visibility=View.GONE}
  email=EditText(requireContext()).apply{hint="ইমেইল";inputType=33}
  password=EditText(requireContext()).apply{hint="পাসওয়ার্ড";inputType=129}
  submit=Button(requireContext()).apply{text="লগইন করুন"}
  switch=Button(requireContext()).apply{text="নতুন অ্যাকাউন্ট খুলুন"}
  val reset=TextView(requireContext()).apply{text="পাসওয়ার্ড ভুলে গেছেন?";setPadding(0,12,0,12);setOnClickListener{vm.requestPasswordReset(email.text.toString())}}
  status=TextView(requireContext())
  root.addView(name);root.addView(phone);root.addView(email);root.addView(password);root.addView(reset);root.addView(submit);root.addView(switch);root.addView(status)
  fun renderMode(){name.visibility=if(signup)View.VISIBLE else View.GONE;phone.visibility=if(signup)View.VISIBLE else View.GONE;reset.visibility=if(signup)View.GONE else View.VISIBLE;submit.text=if(signup)"রেজিস্ট্রেশন করুন" else "লগইন করুন";switch.text=if(signup)"লগইনে ফিরে যান" else "নতুন অ্যাকাউন্ট খুলুন"}
  switch.setOnClickListener{signup=!signup;renderMode()}
  submit.setOnClickListener{
   val cleanEmail=email.text.toString().trim()
   if(signup)vm.signUp(cleanEmail,password.text.toString(),name.text.toString(),phone.text.toString().filter(Char::isDigit))
   else vm.signIn(cleanEmail,password.text.toString())
  }
  renderMode();return ScrollView(requireContext()).apply{addView(root)}
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   submit.isEnabled=!state.isLoading;switch.isEnabled=!state.isLoading
   status.text=state.error?:state.message.orEmpty()
   state.user?.id?.takeIf{it.isNotBlank()&&it!=deliveredUserId}?.let{id->deliveredUserId=id;(requireActivity() as AuthActionsOwner).onAuthCompleted()}
  }}}
 }
}
