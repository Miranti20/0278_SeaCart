package com.example.seacart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seacart.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(val loading: Boolean = false, val error: String? = null, val registered: Boolean = false)

class AuthViewModel(private val repository: AccountRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AuthState())
    val state = mutable.asStateFlow()

    fun submit(register: Boolean, fields: Fields) {
        if (mutable.value.loading) return
        mutable.value = AuthState(loading = true)
        viewModelScope.launch {
            try {
                if (register) repository.register(fields) else repository.login(fields)
                mutable.value = AuthState(registered = register)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.value = AuthState(error = ApiErrorParser.message(e))
            }
        }
    }
}
