package com.rojas.syncpass.data.session

import com.cognitoauth.CognitoTokens
import com.rojas.syncpass.domain.SessionPort
import com.rojas.syncpass.domain.SessionTokens

/** Adapter from the encrypted Cognito storage to the domain session contract. */
class StoredSessionPort(private val store: SessionStore) : SessionPort {
    override fun hasValidSession() = store.hasValidSession()
    override fun restoredTokens() = store.tokens.value?.toDomain()
    override fun save(tokens: SessionTokens) {
        store.save(CognitoTokens(
            accessToken = tokens.accessToken,
            idToken = tokens.idToken,
            refreshToken = null,
            expiresIn = tokens.expiresIn,
        ))
    }
    override fun currentIdToken() = store.currentIdToken()
    override fun clear() = store.clear()

    private fun CognitoTokens.toDomain(): SessionTokens? =
        accessToken?.let { SessionTokens(it, idToken, expiresIn) }
}
