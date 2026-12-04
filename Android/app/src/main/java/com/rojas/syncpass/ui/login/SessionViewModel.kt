package com.rojas.syncpass.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.rojas.syncpass.domain.SessionPort
import com.rojas.syncpass.domain.SessionTokens
import com.rojas.syncpass.di.AccountDependencies
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/** El store del área privada vive hasta logout, cambio de cuenta o cierre de la Activity. */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val session: SessionPort,
    private val accounts: AccountDependencies,
) : ViewModel() {
    private val _owner = MutableStateFlow<ViewModelStoreOwner?>(null)
    val owner = _owner.asStateFlow()
    private var accessToken: String? = null

    init {
        if (session.hasValidSession()) {
            session.restoredTokens()?.let(::activate)
        }
    }

    fun open(tokens: SessionTokens) {
        if (accessToken == tokens.accessToken && _owner.value != null) return
        session.save(tokens)
        release()
        activate(tokens)
    }

    private fun activate(tokens: SessionTokens) {
        accessToken = tokens.accessToken
        _owner.value = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }

    fun idTokenForLogout(): String? = session.currentIdToken()

    fun close() {
        session.clear()
        release()
    }

    private fun release(clearAccount: Boolean = true) {
        _owner.value?.viewModelStore?.clear()
        _owner.value = null
        accessToken = null
        if (clearAccount) accounts.clear()
    }

    override fun onCleared() {
        release(clearAccount = false)
        super.onCleared()
    }
}
