package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.system.measureTimeMillis

class SpeedTestRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun measurePingMs(host: String = "1.1.1.1", port: Int = 443): Int? =
        withContext(Dispatchers.IO) {
            runCatching {
                val socket = Socket()
                val elapsed = measureTimeMillis {
                    socket.connect(InetSocketAddress(host, port), 3500)
                }
                socket.close()
                elapsed.toInt().coerceAtLeast(1)
            }.getOrElse {
                // Fallback HTTPS HEAD latency check
                runCatching {
                    val req = Request.Builder()
                        .url("https://www.google.com/generate_204")
                        .head()
                        .build()
                    val elapsed = measureTimeMillis {
                        client.newCall(req).execute().use { /* measure round trip */ }
                    }
                    elapsed.toInt().coerceAtLeast(1)
                }.getOrNull()
            }
        }

    suspend fun runDownloadSpeedTest(
        onProgress: (phase: String, currentMbps: Double, progress: Float) -> Unit
    ): Result<Pair<Int, Double>> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress("Measuring ping…", 0.0, 0.1f)
            val ping = measurePingMs() ?: error("No internet connection")
            onProgress("Testing download…", 0.0, 0.2f)

            val request = Request.Builder()
                .url("https://speed.cloudflare.com/__down?bytes=5000000")
                .header("Cache-Control", "no-cache")
                .build()

            var totalBytesRead = 0L
            val startNanos = System.nanoTime()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Server returned HTTP ${response.code}")
                }
                val body = response.body ?: error("Empty response")
                val expectedBytes = body.contentLength().takeIf { it > 0L } ?: 5_000_000L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { stream ->
                    var lastEmit = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        totalBytesRead += read
                        val elapsedSec = max(0.05, (System.nanoTime() - startNanos) / 1_000_000_000.0)
                        val now = System.currentTimeMillis()
                        if (now - lastEmit > 120L) {
                            lastEmit = now
                            val mbps = (totalBytesRead * 8.0) / (elapsedSec * 1_000_000.0)
                            val frac = 0.2f + (totalBytesRead.toFloat() / expectedBytes.toFloat()).coerceIn(0f, 1f) * 0.8f
                            onProgress("Testing download…", mbps, frac)
                        }
                    }
                }
            }

            val totalElapsedSec = max(0.05, (System.nanoTime() - startNanos) / 1_000_000_000.0)
            val finalMbps = (totalBytesRead * 8.0) / (totalElapsedSec * 1_000_000.0)
            onProgress("Complete", finalMbps, 1f)
            ping to finalMbps
        }
    }
}
