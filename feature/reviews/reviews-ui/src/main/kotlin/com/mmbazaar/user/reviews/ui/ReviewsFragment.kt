package com.mmbazaar.user.reviews.ui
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
class ReviewsFragment:Fragment(){
 private val vm:ReviewsViewModel by viewModels{(requireActivity() as ReviewsViewModelFactoryOwner).reviewsViewModelFactory()}
 private val productId by lazy{requireArguments().getString(ARG_PRODUCT_ID).orEmpty()}
 private lateinit var rating:RatingBar;private lateinit var comment:EditText;private lateinit var status:TextView;private lateinit var rows:LinearLayout
 override fun onCreateView(inflater:android.view.LayoutInflater,container:ViewGroup?,savedInstanceState:Bundle?):View{
  val root=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(16,12,16,12)}
  rating=RatingBar(requireContext()).apply{numStars=5;stepSize=1f;this.rating=5f}
  comment=EditText(requireContext()).apply{hint="আপনার রিভিউ লিখুন";minLines=3}
  val submit=Button(requireContext()).apply{text="রিভিউ জমা দিন"};status=TextView(requireContext());rows=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL}
  root.addView(rating);root.addView(comment);root.addView(submit);root.addView(status);root.addView(rows)
  submit.setOnClickListener{vm.submit(productId,rating.rating.toInt(),comment.text.toString()){ok->if(ok)comment.text.clear()}}
  return ScrollView(requireContext()).apply{addView(root)}
 }
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){vm.state.collect{state->
   status.text=state.error?:if(state.loading)"লোড হচ্ছে…" else ""
   rows.removeAllViews();state.reviews.forEach{review->rows.addView(TextView(requireContext()).apply{text=review.userName+"  "+"★".repeat(review.rating.coerceIn(0,5))+"\n"+review.text;setPadding(4,10,4,10)})}
  }}}
  vm.load(productId)
 }
 companion object{const val ARG_PRODUCT_ID="product_id"}
}
