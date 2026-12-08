package com.gr4vy.sdk

import android.app.Activity
import com.gr4vy.sdk.models.Gr4vyPaymentMethod
import com.gr4vy.sdk.requests.Gr4vyCheckoutSessionRequest
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/**
 * A failed 3DS call logs its status, not its error body. A body that isn't JSON (a proxy's HTML
 * page, say) becomes the error's message, and the 3DS service's error lines are logged even with
 * debug mode off. Robolectric captures `android.util.Log` in [ShadowLog].
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [26])
class Gr4vyErrorBodyLoggingTest {

    private val page = "<html><body>502 Bad Gateway proxy-page-marker</body></html>"

    @Before
    fun clearLogs() {
        ShadowLog.clear()
    }

    /** Answers the card PUT with 204 and the versioning GET with a proxy's HTML 502 page. */
    private fun proxyErrorOnVersioning(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request()
            val versioning = request.url.encodedPath.endsWith("/three-d-secure-version")
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(if (versioning) 502 else 204)
                .message(if (versioning) "Bad Gateway" else "No Content")
                .body((if (versioning) page else "").toResponseBody(null))
                .build()
        })
        .build()

    @Test
    fun `a versioning error body that isn't JSON isn't logged`() = runTest {
        val gr4vy = Gr4vy(gr4vyId = "acme", token = "t", server = Gr4vyServer.SANDBOX, httpClient = proxyErrorOnVersioning())

        val result = gr4vy.tokenize(
            checkoutSessionId = "session_123",
            cardData = Gr4vyCheckoutSessionRequest(
                paymentMethod = Gr4vyPaymentMethod.Card(
                    number = "4111111111111111",
                    expirationDate = "12/30",
                    securityCode = "123"
                )
            ),
            activity = Robolectric.buildActivity(Activity::class.java).get(),
            authenticate = true
        )

        assertTrue(result.tokenized)
        assertFalse(result.authentication!!.attempted)
        val log = ShadowLog.getLogsForTag("Gr4vySDK").joinToString("\n") { it.msg }
        assertTrue(log, log.contains("Versioning failed: API request failed with status 502"))
        assertFalse("Log contains the error body:\n$log", log.contains("proxy-page-marker"))
    }
}
