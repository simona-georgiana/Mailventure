package com.mailventure.app.demo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The active traveller in the local demo.
 *
 * This is deliberately not authentication: there is no password, token or
 * network call. Switching simply changes which side of the shared on-device
 * letter store the UI is allowed to see.
 */
class DemoSession {
    private val _account = MutableStateFlow<DemoAccount?>(null)
    val account: StateFlow<DemoAccount?> = _account.asStateFlow()

    fun signIn(account: DemoAccount) {
        _account.value = account
    }

    fun signOut() {
        _account.value = null
    }
}
