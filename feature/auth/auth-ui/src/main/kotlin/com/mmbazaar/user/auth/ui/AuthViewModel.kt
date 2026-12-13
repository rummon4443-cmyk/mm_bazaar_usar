package com.mmbazaar.user.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.auth.RequestPasswordResetUseCase
import com.mmbazaar.user.auth.SignInRequest
import com.mmbazaar.user.auth.SignInUseCase
import com.mmbazaar.user.auth.SignOutUseCase
import com.mmbazaar.user.auth.SignUpRequest
import com.mmbazaar.user.auth.SignUpUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val signInUseCase: SignInUseCase,
    private val signUpUseCase: SignUpUseCase,
    private val resetPasswordUseCase: RequestPasswordResetUseCase,
    private val signOutUseCase: SignOutUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun signIn(email: String, password: String) = execute {
        val user = signInUseCase(SignInRequest(email, password))
        _state.value = AuthUiState(user = user, message = "লগইন সফল হয়েছে")
    }

    fun signUp(email: String, password: String, name: String, phone: String = "") = execute {
        val result = signUpUseCase(SignUpRequest(email, password, name, phone))
        _state.value = AuthUiState(user = result.user,
            message = if (result.confirmationRequired) "ইমেইল যাচাই করে অ্যাকাউন্ট সক্রিয় করুন" else "রেজিস্ট্রেশন সফল হয়েছে")
    }

    fun requestPasswordReset(email: String) = execute {
        resetPasswordUseCase(email)
        _state.value = AuthUiState(message = "পাসওয়ার্ড রিসেট লিংক পাঠানো হয়েছে")
    }

    fun signOut() = execute {
        signOutUseCase()
        _state.value = AuthUiState(message = "সাইন আউট সম্পন্ন হয়েছে")
    }

    private fun execute(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, message = null)
            runCatching { block() }.onFailure {
                _state.value = _state.value.copy(isLoading = false, error = it.message ?: "অনুরোধ সম্পন্ন করা যায়নি")
            }
        }
    }
}
