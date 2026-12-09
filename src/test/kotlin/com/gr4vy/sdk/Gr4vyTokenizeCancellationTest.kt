package com.gr4vy.sdk

import android.app.Activity
import com.gr4vy.sdk.models.Gr4vyPaymentMethod
import com.gr4vy.sdk.requests.Gr4vyCheckoutSessionRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A cancellation during a 3DS `tokenize` reaches the caller as a cancellation, not as a
 * `Gr4vyError` and not as an unattempted result.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [26])
class Gr4vyTokenizeCancellationTest {

    /** Answers the card PUT with 204 and cancels during the versioning GET. */
    private fun cancelledOnVersioning(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request()
            if (request.url.encodedPath.endsWith("/three-d-secure-version")) {
                throw CancellationException("caller cancelled")
            }
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(204)
                .message("No Content")
                .body("".toResponseBody(null))
                .build()
        })
        .build()

    @Test
    fun `a cancellation during versioning reaches the caller as a cancellation`() = runTest {
        val gr4vy = Gr4vy(gr4vyId = "acme", token = "t", server = Gr4vyServer.SANDBOX, httpClient = cancelledOnVersioning())
        var outcome: Any? = null

        try {
            outcome = gr4vy.tokenize(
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
        } catch (e: Throwable) {
            outcome = e
        }

        assertTrue("Expected a CancellationException, got $outcome", outcome is CancellationException && outcome !is Gr4vyError)
    }
}
