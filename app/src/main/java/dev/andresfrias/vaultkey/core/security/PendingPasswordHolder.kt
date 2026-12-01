package dev.andresfrias.vaultkey.core.security

import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory handoff for generated passwords between screens.
 * Avoids placing secrets in navigation arguments or back-stack state.
 */
@Singleton
class PendingPasswordHolder @Inject constructor() {
    @Volatile
    private var pending: String? = null

    fun set(password: String) {
        pending = password
    }

    fun consume(): String? {
        val value = pending
        pending = null
        return value
    }
}
