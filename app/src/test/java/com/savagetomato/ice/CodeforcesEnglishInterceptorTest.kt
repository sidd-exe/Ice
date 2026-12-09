package com.savagetomato.ice

import com.savagetomato.ice.data.remote.CodeforcesEnglishInterceptor
import com.savagetomato.ice.data.remote.EnglishHeaderInterceptor
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class CodeforcesEnglishInterceptorTest {

    private class CapturingChain(private val initialRequest: Request) : Interceptor.Chain {
        var capturedRequest: Request? = null

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            capturedRequest = request
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .build()
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 10_000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 10_000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 10_000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    @Test
    fun appendsLangEnAndAcceptLanguageToCodeforcesRequests() {
        val interceptor = CodeforcesEnglishInterceptor()
        val original = Request.Builder()
            .url("https://codeforces.com/api/problemset.problems?tags=dp")
            .build()
        val chain = CapturingChain(original)

        interceptor.intercept(chain)

        val captured = chain.capturedRequest!!
        assertEquals("en", captured.url.queryParameter("lang"))
        assertEquals("dp", captured.url.queryParameter("tags"))
        assertEquals(
            CodeforcesEnglishInterceptor.ACCEPT_LANGUAGE_EN,
            captured.header("Accept-Language")
        )
    }

    @Test
    fun overridesExistingNonEnglishLangParam() {
        val interceptor = CodeforcesEnglishInterceptor()
        val original = Request.Builder()
            .url("https://codeforces.com/api/contest.list?gym=false&lang=ru")
            .build()
        val chain = CapturingChain(original)

        interceptor.intercept(chain)

        val captured = chain.capturedRequest!!
        assertEquals("en", captured.url.queryParameter("lang"))
        assertEquals("false", captured.url.queryParameter("gym"))
    }

    @Test
    fun englishHeaderInterceptorSetsAcceptLanguageHeader() {
        val interceptor = EnglishHeaderInterceptor()
        val original = Request.Builder()
            .url("https://kenkoooo.com/atcoder/resources/merged-problems.json")
            .build()
        val chain = CapturingChain(original)

        interceptor.intercept(chain)

        val captured = chain.capturedRequest!!
        assertEquals(
            CodeforcesEnglishInterceptor.ACCEPT_LANGUAGE_EN,
            captured.header("Accept-Language")
        )
    }
}
