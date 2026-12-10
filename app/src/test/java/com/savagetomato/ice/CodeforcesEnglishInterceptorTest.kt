package com.savagetomato.ice

import com.savagetomato.ice.data.remote.CodeforcesEnglishInterceptor
import com.savagetomato.ice.data.remote.EnglishHeaderInterceptor
import okhttp3.Authenticator
import okhttp3.Cache
import okhttp3.Call
import okhttp3.CertificatePinner
import okhttp3.Connection
import okhttp3.ConnectionPool
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.Proxy
import java.net.ProxySelector
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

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

        override fun withDns(dns: Dns): Interceptor.Chain = this
        override fun withSocketFactory(socketFactory: SocketFactory): Interceptor.Chain = this
        override fun withRetryOnConnectionFailure(retryOnConnectionFailure: Boolean): Interceptor.Chain = this
        override fun withAuthenticator(authenticator: Authenticator): Interceptor.Chain = this
        override fun withCookieJar(cookieJar: CookieJar): Interceptor.Chain = this
        override fun withCache(cache: Cache?): Interceptor.Chain = this
        override fun withProxy(proxy: Proxy?): Interceptor.Chain = this
        override fun withProxySelector(proxySelector: ProxySelector): Interceptor.Chain = this
        override fun withProxyAuthenticator(proxyAuthenticator: Authenticator): Interceptor.Chain = this
        override fun withSslSocketFactory(sslSocketFactory: SSLSocketFactory?, x509TrustManager: X509TrustManager?): Interceptor.Chain = this
        override fun withHostnameVerifier(hostnameVerifier: HostnameVerifier): Interceptor.Chain = this
        override fun withCertificatePinner(certificatePinner: CertificatePinner): Interceptor.Chain = this
        override fun withConnectionPool(connectionPool: ConnectionPool): Interceptor.Chain = this

        override val followSslRedirects: Boolean get() = true
        override val followRedirects: Boolean get() = true
        override val dns: Dns get() = Dns.SYSTEM
        override val socketFactory: SocketFactory get() = SocketFactory.getDefault()
        override val retryOnConnectionFailure: Boolean get() = true
        override val authenticator: Authenticator get() = Authenticator.NONE
        override val cookieJar: CookieJar get() = CookieJar.NO_COOKIES
        override val cache: Cache? get() = null
        override val proxy: Proxy? get() = null
        override val proxySelector: ProxySelector get() = ProxySelector.getDefault()
        override val proxyAuthenticator: Authenticator get() = Authenticator.NONE
        override val sslSocketFactoryOrNull: SSLSocketFactory? get() = null
        override val x509TrustManagerOrNull: X509TrustManager? get() = null
        override val hostnameVerifier: HostnameVerifier get() = HostnameVerifier { _, _ -> true }
        override val certificatePinner: CertificatePinner get() = CertificatePinner.DEFAULT
        override val connectionPool: ConnectionPool get() = ConnectionPool()
        override val eventListener: EventListener get() = EventListener.NONE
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
