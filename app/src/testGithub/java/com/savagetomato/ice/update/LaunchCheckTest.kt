package com.savagetomato.ice.update

import android.app.Application
import com.savagetomato.ice.domain.model.UpdatePreferences
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, manifest = Config.NONE)
class LaunchCheckTest {
    @Test fun freshSnapshotDoesNotSuppressAnotherLaunchCheck() = runBlocking {
        val calls = AtomicInteger()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            calls.incrementAndGet()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK").body("[]".toResponseBody()).build()
        }.build()
        val repo = UpdateRepository(RuntimeEnvironment.getApplication(), client, Json)
        assertTrue(UpdatePreferences().checkOnStartup)
        assertFalse(UpdatePreferences().automaticDownload)
        repeat(2) {
            repo.check(Channel.RELEASE, null, "0.1.0")
            assertNotNull(repo.cached(Channel.RELEASE))
        }
        assertEquals(2, calls.get())
    }
}
