package com.mmbazaar.user.support.ui
import android.widget.LinearLayout
interface SupportActionsOwner {
 fun onSupportOpened(messageContainer:LinearLayout)
 fun onSupportClosed()
}
