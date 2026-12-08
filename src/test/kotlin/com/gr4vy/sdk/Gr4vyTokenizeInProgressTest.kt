package com.gr4vy.sdk

import android.app.Activity
import com.gr4vy.sdk.models.Gr4vyPaymentMethod
import com.gr4vy.sdk.models.Gr4vyTokenizeResult
import com.gr4vy.sdk.requests.Gr4vyCheckoutSessionRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * A second 3DS `tokenize` for a checkout session fails fast while the first is still running.
 *
 * The first call is held at its `PUT …/fields` by an OkHttp interceptor until the test releases it. Every other
 * request gets a synthetic 204 at once, so no network is used.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [26])
class Gr4vyTokenizeInProgressTest {

    private val requests: MutableList<Request> = Collections.synchronizedList(mutableListOf())
    private val firstRequestStarted = CountDownLatch(1)
    private val releaseFirst = CountDownLatch(1)

    @After
    fun release() {
        releaseFirst.countDown()
    }

    private fun response(request: Request, code: Int, message: String, body: String = "") =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(message)
            .body(body.toResponseBody(null))
            .build()

    /** Holds the first request until [releaseFirst], answers later requests with 204 at once, and records them all. */
    private fun gatedClient(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request()
            val isFirst = synchronized(requests) {
                requests.add(request)
                requests.size == 1
            }
            if (isFirst) {
                firstRequestStarted.countDown()
                releaseFirst.await(30, TimeUnit.SECONDS)
            }
            response(request, 204, "No Content")
        })
        .build()

    private fun gr4vy(client: OkHttpClient) = Gr4vy(
        gr4vyId = "acme",
        token = "t",
        server = Gr4vyServer.SANDBOX,
        httpClient = client
    )

    private fun activity(): Activity = Robolectric.buildActivity(Activity::class.java).get()

    private fun cardData() = Gr4vyCheckoutSessionRequest(
        paymentMethod = Gr4vyPaymentMethod.Card(
            number = "4111111111111111",
            expirationDate = "12/30",
            securityCode = "123"
        )
    )

    private fun awaitFirstRequest() {
        assertTrue("First request should start within 10s", firstRequestStarted.await(10, TimeUnit.SECONDS))
    }

    @Test
    fun `second tokenize for the same session fails fast while the first is running`() = runBlocking {
        val client = gatedClient()
        val activity = activity()
        val first = async(Dispatchers.IO) {
            gr4vy(client).tokenize(checkoutSessionId = "session_in_flight", cardData = cardData(), activity = activity)
        }
        awaitFirstRequest()

        // The same session again, from another Gr4vy instance
        val error = try {
            gr4vy(client).tokenize(checkoutSessionId = "session_in_flight", cardData = cardData(), activity = activity)
            null
        } catch (e: Gr4vyError) {
            e
        }

        assertSame(Gr4vyError.TokenizeInProgress, error)
        assertEquals("The second call must send nothing", 1, requests.size)

        releaseFirst.countDown()
        assertTrue(first.await().tokenized)

        // The session can be tokenized again once the first call has finished
        val again = gr4vy(client).tokenize(checkoutSessionId = "session_in_flight", cardData = cardData(), activity = activity)
        assertTrue(again.tokenized)
    }

    @Test
    fun `tokenize for another session runs while the first is running`() = runBlocking {
        val client = gatedClient()
        val activity = activity()
        val held = async(Dispatchers.IO) {
            gr4vy(client).tokenize(checkoutSessionId = "session_held", cardData = cardData(), activity = activity)
        }
        awaitFirstRequest()

        val other = gr4vy(client).tokenize(checkoutSessionId = "session_other", cardData = cardData(), activity = activity)

        assertTrue(other.tokenized)
        releaseFirst.countDown()
        assertTrue(held.await().tokenized)
    }

    @Test
    fun `session is released after tokenize fails`() = runBlocking {
        val failNext = AtomicBoolean(true)
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val request = chain.request()
                if (failNext.getAndSet(false)) {
                    response(request, 500, "Internal Server Error", """{"message":"boom"}""")
                } else {
                    response(request, 204, "No Content")
                }
            })
            .build()
        val activity = activity()

        val error = try {
            gr4vy(client).tokenize(checkoutSessionId = "session_retry", cardData = cardData(), activity = activity)
            null
        } catch (e: Gr4vyError) {
            e
        }
        assertNotNull(error)
        assertNotSame(Gr4vyError.TokenizeInProgress, error)

        val result = gr4vy(client).tokenize(checkoutSessionId = "session_retry", cardData = cardData(), activity = activity)
        assertTrue(result.tokenized)
    }

    @Test
    fun `callback tokenize for the same session fails fast while the first is running`() = runBlocking {
        val client = gatedClient()
        val activity = activity()
        val first = async(Dispatchers.IO) {
            gr4vy(client).tokenize(checkoutSessionId = "session_callback", cardData = cardData(), activity = activity)
        }
        awaitFirstRequest()

        // The callback overloads launch on Dispatchers.Main. An unconfined test dispatcher runs them on this thread,
        // so the Robolectric main looper never needs polling.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val result = try {
            val latch = CountDownLatch(1)
            val captured = AtomicReference<Result<Gr4vyTokenizeResult>>()
            gr4vy(client).tokenize(
                checkoutSessionId = "session_callback",
                cardData = cardData(),
                activity = activity,
                completion = { r: Result<Gr4vyTokenizeResult> ->
                    captured.set(r)
                    latch.countDown()
                }
            )
            assertTrue("Callback should complete within 10s", latch.await(10, TimeUnit.SECONDS))
            captured.get()
        } finally {
            Dispatchers.resetMain()
        }

        assertSame(Gr4vyError.TokenizeInProgress, result.exceptionOrNull())
        assertEquals("The second call must send nothing", 1, requests.size)

        releaseFirst.countDown()
        assertTrue(first.await().tokenized)
    }
}
