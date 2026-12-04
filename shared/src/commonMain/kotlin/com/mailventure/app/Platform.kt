package com.mailventure.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
