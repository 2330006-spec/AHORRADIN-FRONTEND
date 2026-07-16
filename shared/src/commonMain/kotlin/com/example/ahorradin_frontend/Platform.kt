package com.example.ahorradin_frontend

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform