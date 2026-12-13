package com.mmbazaar.user.orders.ui
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.appcompat.app.AlertDialog
import android.widget.Button
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import java.util.Locale
class OrdersFragment:Fragment(){
 private val vm:OrdersViewModel by viewModels{(requireActivity() as OrdersViewModelFactoryOwner).ordersViewModelFactory()}
 private lateinit var root:LinearLayout
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(16,12,16,12)}
  return android.widget.ScrollView(requireContext()).apply{addView(root)}
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   root.removeAllViews()
   if(state.isLoading)root.addView(TextView(requireContext()).apply{text="অর্ডার লোড হচ্ছে…"})
   state.errorMessage?.let{error->root.addView(TextView(requireContext()).apply{text=error})}
   state.selectedOrder?.let{details->
    root.addView(TextView(requireContext()).apply{text="অর্ডার #"+details.summary.orderNumber+"\nস্ট্যাটাস: "+details.summary.status+"\nমোট: ৳"+String.format(Locale.US,"%,.0f",details.summary.total)+"\nঠিকানা: "+details.deliveryAddress.orEmpty()+"\nপেমেন্ট: "+details.paymentMethod.orEmpty()+"\nনোট: "+details.customerNote.orEmpty();setPadding(8,12,8,12);textSize=15f})
    details.trackingEvents.forEach{event->root.addView(TextView(requireContext()).apply{text=event.status+"  "+event.description.orEmpty()+"  "+event.occurredAt.orEmpty();setPadding(8,8,8,8)})}
    if(details.summary.status.equals("pending",true)){
     root.addView(Button(requireContext()).apply{
      text="অর্ডার বাতিল করুন"
      setOnClickListener{
       AlertDialog.Builder(requireContext()).setMessage("আপনি কি এই অর্ডারটি বাতিল করতে চান?")
        .setPositiveButton("হ্যাঁ, বাতিল করুন"){_,_->vm.cancel(details.summary.id)}
        .setNegativeButton("ফিরে যান",null).show()
      }
     })
    }
   }else{
    if(!state.isLoading&&state.orders.isEmpty())root.addView(TextView(requireContext()).apply{text="এখনো কোনো অর্ডার নেই";setPadding(8,24,8,24)})
    state.orders.forEach{order->root.addView(TextView(requireContext()).apply{text="#"+order.orderNumber+"\n"+order.status+"  •  ৳"+String.format(Locale.US,"%,.0f",order.total)+"\n"+order.createdAt;setPadding(10,14,10,14);setOnClickListener{vm.loadDetails(order.id)}})}
   }
  }}}
  vm.refresh()
 }
}
