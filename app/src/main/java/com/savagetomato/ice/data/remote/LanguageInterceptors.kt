package com.savagetomato.ice.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Forces English (`lang=en` + `Accept-Language`) on every Codeforces API request.
 */
class CodeforcesEnglishInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val updatedUrl = original.url.newBuilder()
            .setQueryParameter("lang", "en")
            .build()
        val updatedRequest = original.newBuilder()
            .url(updatedUrl)
            .header("Accept-Language", ACCEPT_LANGUAGE_EN)
            .build()
        return chain.proceed(updatedRequest)
    }

    companion object {
        const val ACCEPT_LANGUAGE_EN = "en-US,en;q=0.9"
    }
}

/**
 * Sets `Accept-Language: en-US,en;q=0.9` on AtCoder and Kenkoooo requests.
 */
class EnglishHeaderInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val updatedRequest = chain.request().newBuilder()
            .header("Accept-Language", CodeforcesEnglishInterceptor.ACCEPT_LANGUAGE_EN)
            .build()
        return chain.proceed(updatedRequest)
    }
}
