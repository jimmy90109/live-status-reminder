package com.github.jimmy90109.livestatus

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Fixed HTTPS host, no redirects/cookies/credentials, bounded reads, cancellable requests. */
internal object ElectionHttp {
    suspend fun get(
        url: String,
        open: (URI) -> HttpURLConnection = { it.toURL().openConnection() as HttpURLConnection },
    ): ElectionHttpResponse = coroutineScope {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.host == "vote.cec.gov.tw" && uri.port == -1 &&
            uri.userInfo == null && uri.query == null && uri.fragment == null &&
            uri.path.startsWith("/2026-local/zh-TW/") && !uri.path.contains(".."))
        suspendCancellableCoroutine { continuation ->
            val connection = AtomicReference<HttpURLConnection?>()
            val worker = launch(Dispatchers.IO) {
                try {
                    val request = open(uri)
                    connection.set(request)
                    ensureActive()
                    request.apply {
                        instanceFollowRedirects = false
                        connectTimeout = 5_000
                        readTimeout = 5_000
                        useCaches = false
                        setRequestProperty("Accept", "text/html")
                        setRequestProperty("User-Agent", "LiveStatus/1.4.1")
                    }
                    val status = request.responseCode
                    val body = if (status == 200) {
                        require(request.contentType?.substringBefore(';')?.trim()?.equals("text/html", true) == true)
                        request.inputStream.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                if (output.size() + count > 1_048_576) throw IOException("Official response too large")
                                output.write(buffer, 0, count)
                            }
                            output.toString(Charsets.UTF_8.name())
                        }
                    } else ""
                    if (continuation.isActive) continuation.resume(ElectionHttpResponse(status, body))
                } catch (exception: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                } finally {
                    connection.get()?.disconnect()
                }
            }
            continuation.invokeOnCancellation {
                connection.get()?.disconnect()
                worker.cancel()
            }
        }
    }
}
