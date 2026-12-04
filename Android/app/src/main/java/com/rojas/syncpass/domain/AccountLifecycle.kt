package com.rojas.syncpass.domain

/** Invalida los recursos de la cuenta sin exponer su composición a presentación. */
interface AccountLifecycle {
    fun clear()
}
