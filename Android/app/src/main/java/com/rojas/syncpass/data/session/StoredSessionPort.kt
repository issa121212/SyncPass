package com.rojas.syncpass.data.session

import com.cognitoauth.CognitoTokens
import com.rojas.syncpass.domain.SessionPort
import com.rojas.syncpass.domain.SessionTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Adapter from the encrypted Cognito storage to the domain session contract. */
class StoredSessionPort(private val store: SessionStore) : SessionPort {
    private val mutableTokens = MutableStateFlow(store.tokens.value?.toDomain())
    override val tokens = mutableTokens.asStateFlow()

    override fun hasValidSession() = store.hasValidSession()
    override fun save(tokens: SessionTokens) {
        store.save(CognitoTokens(
            accessToken = tokens.accessToken,
            idToken = tokens.idToken,
            refreshToken = null,
            expiresIn = tokens.expiresIn,
        ))
        mutableTokens.value = tokens
    }
    override fun currentIdToken() = store.currentIdToken()
    override fun clear() { store.clear(); mutableTokens.value = null }

    private fun CognitoTokens.toDomain() = SessionTokens(accessToken, idToken, expiresIn)
}
