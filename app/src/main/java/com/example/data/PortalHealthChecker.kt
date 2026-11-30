package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class PortalHealthChecker {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkPortal(portal: MatejPortal): PortalHealthState = withContext(Dispatchers.IO) {
        val startNanos = System.nanoTime()
        runCatching {
            val headRequest = Request.Builder()
                .url(portal.url)
                .head()
                .build()
            client.newCall(headRequest).execute().use { response ->
                if (response.code == 405) {
                    val getRequest = Request.Builder()
                        .url(portal.url)
                        .get()
                        .build()
                    client.newCall(getRequest).execute().use { getResponse ->
                        val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                        PortalHealthState.Reachable(
                            httpCode = getResponse.code,
                            latencyMs = elapsedMs,
                        )
                    }
                } else {
                    val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                    PortalHealthState.Reachable(
                        httpCode = response.code,
                        latencyMs = elapsedMs,
                    )
                }
            }
        }.getOrElse { error ->
            PortalHealthState.Unreachable(
                reason = error.localizedMessage ?: "Connection failed",
            )
        }
    }
}
