package com.github.jimmy90109.livestatus

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ElectionHttpTest {
    private val url = OfficialElectionSource.BASE + "indexP.html"
    private open class Connection(private val status: Int = 200, private val bytes: ByteArray = "官方資料".toByteArray()) :
        HttpURLConnection(URL("https://vote.cec.gov.tw/")) {
        @Volatile var closed = false
        override fun connect() = Unit
        override fun disconnect() { closed = true }
        override fun usingProxy() = false
        override fun getResponseCode() = status
        override fun getContentType() = "text/html; charset=UTF-8"
        override fun getInputStream(): InputStream = ByteArrayInputStream(bytes)
    }

    @Test fun onlyFixedHttpsPublicHostIsAllowed() = runBlocking {
        for (invalid in listOf("http://vote.cec.gov.tw/2026-local/zh-TW/indexP.html", "https://evil.example/2026-local/zh-TW/indexP.html",
            "https://vote.cec.gov.tw:444/2026-local/zh-TW/indexP.html", url + "?pin=1234", url + "#fragment",
            "https://user@vote.cec.gov.tw/2026-local/zh-TW/indexP.html", "https://vote.cec.gov.tw/2026-local/zh-TW/../private")) {
            var opened = false
            try { ElectionHttp.get(invalid) { opened = true; Connection() }; fail() } catch (_: IllegalArgumentException) { }
            assertFalse(opened)
        }
    }

    @Test fun responseIsBoundedAndConnectionClosesOnSuccessOrFailure() = runBlocking {
        val success = Connection()
        assertEquals("官方資料", ElectionHttp.get(url) { success }.body)
        assertTrue(success.closed)
        assertFalse(success.instanceFollowRedirects)
        assertEquals(5000, success.connectTimeout)
        assertEquals(5000, success.readTimeout)
        val oversized = Connection(bytes = ByteArray(1_048_577))
        try { ElectionHttp.get(url) { oversized }; fail() } catch (_: IOException) { }
        assertTrue(oversized.closed)
        val redirect = Connection(status = 302)
        assertEquals(ElectionHttpResponse(302, ""), ElectionHttp.get(url) { redirect })
        assertTrue(redirect.closed)
    }

    @Test fun cancellationDisconnectsBlockedReadPromptly() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val disconnected = CountDownLatch(1)
        val connection = object : Connection() {
            override fun getInputStream() = object : InputStream() {
                override fun read(): Int {
                    started.complete(Unit)
                    check(disconnected.await(2, TimeUnit.SECONDS)) { "Request did not disconnect" }
                    throw IOException("Disconnected")
                }
            }
            override fun disconnect() { super.disconnect(); disconnected.countDown() }
        }
        val job = launch { ElectionHttp.get(url) { connection } }
        withTimeout(1500) { started.await(); job.cancelAndJoin() }
        assertTrue(connection.closed)
    }
}
