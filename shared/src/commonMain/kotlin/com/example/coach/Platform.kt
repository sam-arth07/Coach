package com.example.coach

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform