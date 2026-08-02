package com.example.coach.core.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Background scope for Remote repositories' own prefetch/polling work
 * (profile StateFlow initial fetch, thread-list polling) — outlives any
 * single ViewModel, lives for the process (mirrors the singleton
 * repositories themselves in di/AppModule.kt).
 */
fun createRepositoryScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
