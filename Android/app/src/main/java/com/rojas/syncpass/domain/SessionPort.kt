package com.rojas.syncpass.domain

/** Contrato de sesión que evita exponer preferencias o tokens del proveedor a presentación. */
data class SessionTokens(val accessToken: String, val idToken: String?, val expiresIn: Long?)

interface SessionPort {
    fun hasValidSession(): Boolean
    fun restoredTokens(): SessionTokens?
    fun save(tokens: SessionTokens)
    fun currentIdToken(): String?
    fun clear()
}
