package com.rojas.syncpass.domain

import kotlinx.coroutines.flow.StateFlow

/** Contrato de sesión que evita exponer preferencias o tokens del proveedor a presentación. */
data class SessionTokens(val accessToken: String, val idToken: String?, val expiresIn: Long?)

interface SessionPort {
    val tokens: StateFlow<SessionTokens?>
    fun hasValidSession(): Boolean
    fun save(tokens: SessionTokens)
    fun currentIdToken(): String?
    fun clear()
}
