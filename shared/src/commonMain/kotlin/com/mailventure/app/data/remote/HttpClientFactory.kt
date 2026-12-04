package com.mailventure.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout

/** Shared HTTP configuration used by every platform engine. */
fun HttpClientConfig<*>.mailventureClientConfig() {
    expectSuccess = false
    install(HttpTimeout) {
        requestTimeoutMillis = 20_000
        connectTimeoutMillis = 15_000
        socketTimeoutMillis = 20_000
    }
}

/** Creates an HttpClient backed by the platform's native engine. */
expect fun createPlatformHttpClient(): HttpClient
