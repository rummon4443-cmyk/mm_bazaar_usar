package com.mmbazaar.user.account.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class AccountFragment : Fragment() {
    private val viewModel: AccountViewModel by viewModels {
        (requireActivity() as AccountViewModelFactoryOwner).accountViewModelFactory()
    }
    private lateinit var identity: TextView
    private lateinit var loyalty: TextView
    private lateinit var name: EditText
    private lateinit var phone: EditText
    private lateinit var address: EditText
    private lateinit var status: TextView
    private lateinit var addresses: TextView

    private val loggedIn: Boolean
        get() = arguments?.getBoolean(ARG_LOGGED_IN, false) == true

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val actions = requireActivity() as AccountActionsOwner
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
        }
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            background = context.getDrawable(com.mmbazaar.user.feature.account.ui.R.drawable.bg_account_card)
        }
        card.addView(TextView(context).apply { text = if (loggedIn) "আপনার অ্যাকাউন্ট" else "MM BAZAAR অ্যাকাউন্ট"; textSize = 12f })
        identity = TextView(context).apply { textSize = 20f; setTypeface(null, android.graphics.Typeface.BOLD); setPadding(0, 5, 0, 4) }
        card.addView(identity)
        loyalty = TextView(context).apply { textSize = 12f }
        card.addView(loyalty)
        root.addView(card)

        if (loggedIn) {
            root.addView(TextView(context).apply { text = "প্রোফাইল ও ঠিকানা"; textSize = 16f; setPadding(0, 18, 0, 8) })
            name = EditText(context).apply { hint = "নাম" }
            phone = EditText(context).apply { hint = "মোবাইল"; inputType = 3 }
            address = EditText(context).apply { hint = "ঠিকানা"; minLines = 2 }
            root.addView(name)
            root.addView(phone)
            root.addView(address)
            root.addView(Button(context).apply {
                text = "প্রোফাইল সংরক্ষণ"
                setOnClickListener { viewModel.save(name.text.toString(), phone.text.toString(), address.text.toString()) }
            })
            status = TextView(context).apply { setPadding(0, 6, 0, 6) }
            addresses = TextView(context).apply { setPadding(0, 4, 0, 8) }
            root.addView(status)
            root.addView(addresses)
        }

        fun section(title: String) {
            root.addView(TextView(context).apply {
                text = title
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(2, 18, 0, 7)
            })
        }
        fun action(title: String, click: () -> Unit, destructive: Boolean = false) {
            root.addView(Button(context).apply {
                text = title
                gravity = android.view.Gravity.CENTER_VERTICAL
                if (destructive) setTextColor(0xFFB3261E.toInt())
                setOnClickListener { click() }
            }, LinearLayout.LayoutParams(-1, 48).apply { bottomMargin = 6 })
        }

        section(if (loggedIn) "অ্যাকাউন্ট" else "শুরু করুন")
        if (loggedIn) {
            action("আমার অর্ডার", actions::openAccountOrders)
            action("নোটিফিকেশন", actions::openAccountNotifications)
            action("অর্ডার ট্র্যাক করুন", actions::openAccountTracking)
            action("এডমিনের সঙ্গে চ্যাট", actions::openAccountChat)
        } else {
            action("লগইন / নতুন অ্যাকাউন্ট", actions::openAccountAuth)
            action("আমার অর্ডারসমূহ", actions::openAccountOrders)
            action("অর্ডার ট্র্যাক করুন", actions::openAccountTracking)
        }
        section("সহায়তা ও তথ্য")
        action("রিটার্ন পলিসি", click = { actions.openAccountPolicy("policy_return", "রিটার্ন পলিসি") })
        action("প্রাইভেসি পলিসি", click = { actions.openAccountPolicy("policy_privacy", "প্রাইভেসি পলিসি") })
        action("আমাদের সম্পর্কে", click = { actions.openAccountPolicy("policy_about", "আমাদের সম্পর্কে") })
        action("হটলাইন কল", actions::openAccountHelpline)
        section("আমাদের সঙ্গে যুক্ত থাকুন")
        action("Facebook পেজ", click = { actions.openAccountExternal("https://www.facebook.com/profile.php?id=61596001466743") })
        action("YouTube চ্যানেল", click = { actions.openAccountExternal("https://www.youtube.com/@mm-bazaar") })
        action("TikTok", click = { actions.openAccountExternal("https://www.tiktok.com/@mmbazaar2026") })
        action("Google Business Profile", click = { actions.openAccountExternal("https://share.google/5HJY8f60n2tOjSrXX") })
        if (loggedIn) {
            section("সেশন")
            action("লগআউট", actions::accountSignOut, destructive = true)
        }
        return ScrollView(context).apply { isFillViewport = true; addView(root) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (!loggedIn) {
            identity.text = "স্বাগতম"
            loyalty.text = "লগইন করে অর্ডার ও প্রোফাইল পরিচালনা করুন"
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    state.profile?.let { profile ->
                        identity.text = profile.name.ifBlank { profile.email.ifBlank { "আমার অ্যাকাউন্ট" } }
                        loyalty.text = "★ Loyalty Points: ${profile.loyaltyPoints}"
                        if (!name.hasFocus()) name.setText(profile.name)
                        if (!phone.hasFocus()) phone.setText(profile.phone)
                        if (!address.hasFocus()) address.setText(profile.address)
                    }
                    status.text = state.error ?: if (state.loading) "লোড হচ্ছে…" else " "
                    addresses.text = state.addresses.joinToString("\\n") { "ঠিকানা: ${it.address}" }
                }
            }
        }
        viewModel.refresh()
    }

    companion object {
        const val ARG_LOGGED_IN = "account_logged_in"
        fun newInstance(loggedIn: Boolean) = AccountFragment().apply {
            arguments = Bundle().apply { putBoolean(ARG_LOGGED_IN, loggedIn) }
        }
    }
}
