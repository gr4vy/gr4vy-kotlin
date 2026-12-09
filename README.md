# Gr4vy Kotlin SDK

Developer-friendly & type-safe Kotlin SDK specifically catered to leverage *Gr4vy* API.

<div align="left">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.3%2B-orange?style=for-the-badge">
    <img alt="Platforms" src="https://img.shields.io/badge/Platforms-Android-yellowgreen?style=for-the-badge">
    <img alt="Maven Central" src="https://img.shields.io/maven-central/v/com.gr4vy/gr4vy-kotlin.svg?style=for-the-badge">
    <img alt="Build Status" src="https://img.shields.io/github/actions/workflow/status/gr4vy/gr4vy-kotlin/build.yml?branch=main&style=for-the-badge">
</div>

## Summary <!-- omit from toc -->

The official Gr4vy SDK for Kotlin provides a convenient way to interact with the Gr4vy API from your Android application. This SDK allows you to seamlessly integrate Gr4vy's powerful payment orchestration capabilities.

This SDK is designed to simplify development, reduce boilerplate code, and help you get up and running with Gr4vy quickly and efficiently. It handles authentication, request management, and provides easy-to-use suspend/callback methods for all API endpoints.

A [Kotlin client app](https://github.com/gr4vy/gr4vy-kotlin-client-app) that uses this SDK is available for demo and testing purposes.

- [SDK Installation](#sdk-installation)
  - [Getting started](#getting-started)
  - [Minimum Requirements](#minimum-requirements)
  - [Gradle](#gradle)
  - [Maven](#maven)
- [SDK Example Usage](#sdk-example-usage)
  - [Example](#example)
- [Merchant account ID selection](#merchant-account-id-selection)
- [Timeout Configuration](#timeout-configuration)
  - [SDK-Level Timeout](#sdk-level-timeout)
  - [Per-Request Timeout](#per-request-timeout)
  - [Default Timeout Values](#default-timeout-values)
- [Available Operations](#available-operations)
  - [Tokenize card details](#tokenize-card-details)
  - [Tokenize card details with 3D Secure authentication](#tokenize-card-details-with-3d-secure-authentication)
  - [Tokenize stored payment method](#tokenize-stored-payment-method)
  - [List available payment options](#list-available-payment-options)
  - [Get card details](#get-card-details)
  - [List buyer's payment methods](#list-buyers-payment-methods)
- [3D Secure Authentication](#3d-secure-authentication)
  - [Overview](#overview)
  - [Customizing the 3DS UI](#customizing-the-3ds-ui)
- [Error Handling](#error-handling)
  - [Example](#example-1)
- [Server Selection](#server-selection)
  - [Select Server by Name](#select-server-by-name)
- [Debugging](#debugging)
  - [Debug Mode](#debug-mode)
- [Memory Management](#memory-management)
- [Support](#support)
- [License](#license)

## SDK Installation

### Getting started

Android API 26+ (Android 8.0) is required.

The samples below show how the published SDK artifact is used:

### Minimum Requirements

- **Android API 26+** (Android 8.0)
- **Kotlin 2.3+** (the SDK is built with Kotlin 2.4)
- **Coroutines support**

### Gradle

Add the following to your `build.gradle.kts` (Module: app):

```kotlin
dependencies {
    implementation("com.gr4vy:gr4vy-kotlin:2.0.1")
}
```

Or in Groovy syntax (`build.gradle`):

```groovy
dependencies {
    implementation 'com.gr4vy:gr4vy-kotlin:2.0.1'
}
```

### Maven

Add the following to your `pom.xml`:

```xml
<dependency>
    <groupId>com.gr4vy</groupId>
    <artifactId>gr4vy-kotlin</artifactId>
    <version>2.0.1</version>
</dependency>
```

## SDK Example Usage

### Example

```kotlin
import com.gr4vy.sdk.*
import com.gr4vy.sdk.requests.*
import com.gr4vy.sdk.models.*
import kotlinx.coroutines.*

class PaymentActivity : AppCompatActivity() {
    
    private lateinit var gr4vy: Gr4vy
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            gr4vy = Gr4vy(
                gr4vyId = "example",
                token = "your_jwt_token", // Optional
                merchantId = "merchant_123", // Optional
                server = Gr4vyServer.SANDBOX,
                timeout = 30.0, // Optional
                debugMode = true // Optional
            )
            
            // Create payment options request
            val request = Gr4vyPaymentOptionRequest(
                merchantId = "merchant_123",
                metadata = mapOf("order_id" to "12345"),
                country = "US",
                currency = "USD",
                amount = 1299,
                locale = "en-US",
                cartItems = null
            )
            
            // Get payment options using suspend function
            lifecycleScope.launch {
                try {
                    val paymentOptions = gr4vy.paymentOptions.list(request)
                    println("Available payment options: ${paymentOptions.data.items.size}")
                } catch (error: Gr4vyError) {
                    println("Error: $error")
                }
            }
            
        } catch (error: Gr4vyError) {
            println("SDK initialization error: $error")
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clean up sensitive data
        gr4vy.dispose()
    }
}
```

## Merchant account ID selection

Depending on the API used, you might need to explicitly define a merchant account ID to use. When using the SDK, you can set the `merchantId` at the SDK level, or, on some requests directly.

```kotlin
val request = Gr4vyPaymentOptionRequest(
    merchantId = "merchant_123",
    metadata = mapOf("order_id" to "12345"),
    country = "US",
    currency = "USD",
    amount = 1299,
    locale = "en-US",
    cartItems = null
)
```

Alternatively, the merchant account ID can also be set when initializing the SDK.

```kotlin
val gr4vy = Gr4vy(
    gr4vyId = "example",
    token = "your_jwt_token",
    merchantId = "merchant_123", // Set the default merchant ID
    server = Gr4vyServer.SANDBOX,
    debugMode = true
)
```

## Timeout Configuration

The SDK supports configuring request timeouts both at the SDK level (for all requests) and per individual request. This allows you to control how long the SDK will wait for API responses before timing out.

### SDK-Level Timeout

You can set a default timeout for all requests when initializing the SDK. This timeout will be used for all API calls unless overridden at the request level.

```kotlin
val gr4vy = Gr4vy(
    gr4vyId = "example",
    token = "your_jwt_token",
    merchantId = "merchant_123",
    server = Gr4vyServer.SANDBOX,
    timeout = 45.0, // Set default timeout to 45 seconds
    debugMode = true
)
```

### Per-Request Timeout

You can override the SDK-level timeout for individual requests by specifying the `timeout` parameter in request objects:

```kotlin
// Payment Options with custom timeout
val paymentOptionsRequest = Gr4vyPaymentOptionRequest(
    merchantId = "merchant_123",
    metadata = mapOf("order_id" to "12345"),
    country = "US",
    currency = "USD",
    amount = 1299,
    locale = "en-US",
    cartItems = null,
    timeout = 60.0 // Override to 60 seconds for this request
)

// Card Details with custom timeout
val cardDetailsRequest = Gr4vyCardDetailsRequest(
    timeout = 20.0, // Override to 20 seconds for this request
    cardDetails = cardDetails
)

// Buyers Payment Methods with custom timeout
val buyersRequest = Gr4vyBuyersPaymentMethodsRequest(
    merchantId = "merchant_123",
    timeout = 30.0, // Override to 30 seconds for this request
    paymentMethods = paymentMethods
)
```

### Default Timeout Values

- **SDK Default**: 30 seconds (if not specified during initialization)
- **Request Override**: Uses SDK default if not specified per request

> **Note**: Timeout values are specified in seconds as `Double`.

## Available Operations

### Tokenize card details

Stores the card details you collected into a Gr4vy checkout session without 3D Secure authentication.

```kotlin
// Create card data
val cardData = Gr4vyCardData(
    paymentMethod = Gr4vyPaymentMethod.Card(
        number = "4111111111111111",
        expirationDate = "12/25",
        securityCode = "123"
    )
)

// Tokenize card data into checkout session (suspend function)
lifecycleScope.launch {
    try {
        val response = gr4vy.tokenize(
            checkoutSessionId = "session_123",
            cardData = Gr4vyCheckoutSessionRequest(paymentMethod = cardData.paymentMethod)
        )
        println("Payment method tokenized successfully: ${response.data.status}")
    } catch (error: Gr4vyError) {
        println("Error tokenizing payment method: $error")
    }
}

// Callback version
gr4vy.tokenize(
    checkoutSessionId = "session_123",
    cardData = Gr4vyCheckoutSessionRequest(paymentMethod = cardData.paymentMethod)
) { result ->
    when {
        result.isSuccess -> {
            val response = result.getOrNull()
            println("Payment method tokenized successfully: ${response?.data?.status}")
        }
        result.isFailure -> {
            println("Error tokenizing payment method: ${result.exceptionOrNull()}")
        }
    }
}
```

### Tokenize card details with 3D Secure authentication

Stores card details with optional 3D Secure authentication. When authentication is enabled, the SDK will automatically handle 3DS Secure flows.

```kotlin
// Create card data
val cardData = Gr4vyCheckoutSessionRequest(
    paymentMethod = Gr4vyPaymentMethod.Card(
        number = "4111111111111111",
        expirationDate = "12/25",
        securityCode = "123"
    )
)

// Tokenize with 3DS authentication (suspend function)
lifecycleScope.launch {
    try {
        val result = gr4vy.tokenize(
            checkoutSessionId = "session_123",
            cardData = cardData,
            activity = this@PaymentActivity,
            sdkMaxTimeoutMinutes = 5,
            authenticate = true
        )
        
        if (result.tokenized) {
            println("Payment method tokenized successfully")
            
            // Check authentication details
            result.authentication?.let { auth ->
                println("3DS attempted: ${auth.attempted}")
                println("Authentication type: ${auth.type}")
                println("Transaction status: ${auth.transactionStatus}")
                
                if (auth.hasCancelled) {
                    println("User cancelled authentication")
                }
                if (auth.hasTimedOut) {
                    println("Authentication timed out")
                }
            }
        }
    } catch (error: Gr4vyError) {
        println("Error tokenizing payment method: $error")
    }
}

// Callback version
gr4vy.tokenize(
    checkoutSessionId = "session_123",
    cardData = cardData,
    activity = this@PaymentActivity,
    sdkMaxTimeoutMinutes = 5,
    authenticate = true
) { result ->
    when {
        result.isSuccess -> {
            val tokenizeResult = result.getOrNull()
            if (tokenizeResult?.tokenized == true) {
                println("Payment method tokenized successfully")
                tokenizeResult.authentication?.let { auth ->
                    println("Transaction status: ${auth.transactionStatus}")
                }
            }
        }
        result.isFailure -> {
            println("Error tokenizing payment method: ${result.exceptionOrNull()}")
        }
    }
}
```

**Parameters:**
- `checkoutSessionId`: The checkout session ID from Gr4vy
- `cardData`: The payment method data to tokenize
- `activity`: The Activity context for presenting 3DS challenge
- `sdkMaxTimeoutMinutes`: Maximum time for 3DS authentication in minutes (default: 5)
- `authenticate`: This controls if we should attempt to authenticate the card data (default: false)
- `uiCustomization`: (Optional) UI customization for the 3DS challenge screen
- `preferredScheme`: (Optional) The Gr4vy scheme ID the cardholder chose on a co-badged card (for example `carte-bancaire`), sent as `preferredScheme`. 3DS runs on this scheme. If the card doesn't carry it, Gr4vy uses the card's primary scheme. If the scheme isn't set up for 3DS, or isn't a Gr4vy scheme ID, `authentication.attempted` is `false`. Only used when `authenticate` is `true`.

**Returns:** `Gr4vyTokenizeResult` containing:
- `tokenized`: Boolean indicating if tokenization was successful
- `authentication`: Optional `Gr4vyAuthentication` object with authentication details

The `authentication` object contains the following properties:

| Property            | Type             | Description                                                      |
| ------------------- | ---------------- | ---------------------------------------------------------------- |
| `transactionStatus` | `"Y"`            | The transaction was successful                                   |
|                     | `"N"`            | The transaction failed.                                          |
|                     | `null`           | The transaction status is unknown                                |
| `type`              | `null`           | The flow failed because the card used is not enrolled            |
|                     | `"challenge"`    | The flow required the user to perform a challenge                |
|                     | `"frictionless"` | The flow was successful without requiring a challenge            |
|                     | `"error"`        | The flow encountered an error during the process                 |
| `attempted`         | `boolean`        | Indicates if authentication was attempted                        |
| `hasTimedOut`       | `boolean`        | Indicates if the authentication process timed out                |
| `hasCancelled`      | `boolean`        | Indicates if the user cancelled the challenge                    |

### Tokenize stored payment method

Tokenizes a previously stored payment method using its ID. The security code (CVV) can optionally be provided for additional verification.
```kotlin
// Rename variable to better reflect its purpose
val storedPaymentMethodRequest = Gr4vyCheckoutSessionRequest(
    paymentMethod = Gr4vyPaymentMethod.Id(
        id = "b7e3a2c2-1f4b-4e8a-9c2d-2e7e2b8e9c2d", // stored payment method id (UUID)
        securityCode = "123" // optional
    )
)

// Tokenize stored payment method (suspend function)
lifecycleScope.launch {
    try {
        val response = gr4vy.tokenize(
            checkoutSessionId = "session_123",
            cardData = storedPaymentMethodRequest
        )
        println("Stored payment method tokenization complete: tokenized=${response.tokenized}")
    } catch (error: Gr4vyError) {
        println("Error tokenizing stored payment method: $error")
    }
}

// Callback version
gr4vy.tokenize(
    checkoutSessionId = "session_123",
    cardData = storedPaymentMethodRequest
) { result ->
    when {
        result.isSuccess -> println("Stored payment method tokenization complete")
        result.isFailure -> println("Error tokenizing stored payment method: ${result.exceptionOrNull()}")
    }
}
```

### List available payment options

List the available payment options that can be presented at checkout.

```kotlin
// Create request
val request = Gr4vyPaymentOptionRequest(
    merchantId = "merchant_123", // Optional, uses SDK merchantId if not provided
    metadata = mapOf("order_id" to "12345"),
    country = "US",
    currency = "USD",
    amount = 1299,
    locale = "en-US",
    cartItems = null
)

// Suspend function
lifecycleScope.launch {
    try {
        val paymentOptions = gr4vy.paymentOptions.list(request)
        println("Available payment options: ${paymentOptions.data.items.size}")
    } catch (error: Gr4vyError) {
        println("Error fetching payment options: $error")
    }
}

// Callback version
gr4vy.paymentOptions.list(request) { result ->
    when {
        result.isSuccess -> {
            val paymentOptions = result.getOrNull()
            println("Available payment options: ${paymentOptions?.data?.items?.size}")
        }
        result.isFailure -> {
            println("Error fetching payment options: ${result.exceptionOrNull()}")
        }
    }
}
```

### Get card details

Get details about a particular card based on its BIN, the checkout country/currency, and more.

```kotlin
// Create card details object
val cardDetails = Gr4vyCardDetails(
    currency = "USD",
    amount = "1299",
    bin = "411111",
    country = "US",
    intent = "capture"
)

// Create request
val request = Gr4vyCardDetailsRequest(
    timeout = 30.0,
    cardDetails = cardDetails
)

// Suspend function
lifecycleScope.launch {
    try {
        val cardDetailsResponse = gr4vy.cardDetails.get(request)
        println("Card brand: ${cardDetailsResponse.data.scheme}")
        println("Card type: ${cardDetailsResponse.data.cardType}")
    } catch (error: Gr4vyError) {
        println("Error fetching card details: $error")
    }
}

// Callback version
gr4vy.cardDetails.get(request) { result ->
    when {
        result.isSuccess -> {
            val cardDetailsResponse = result.getOrNull()
            println("Card brand: ${cardDetailsResponse?.data?.scheme}")
            println("Card type: ${cardDetailsResponse?.data?.cardType}")
        }
        result.isFailure -> {
            println("Error fetching card details: ${result.exceptionOrNull()}")
        }
    }
}
```

### List buyer's payment methods

List all the stored payment methods for a buyer, filtered by the checkout's currency and country.

```kotlin
// Create payment methods criteria
val paymentMethods = Gr4vyBuyersPaymentMethods(
    buyerId = "buyer_123",
    buyerExternalIdentifier = "external_456",
    sortBy = Gr4vySortBy.LAST_USED_AT.value,
    orderBy = Gr4vyOrderBy.DESC.value,
    country = "US",
    currency = "USD"
)

// Create request
val request = Gr4vyBuyersPaymentMethodsRequest(
    merchantId = "merchant_123", // Optional
    timeout = 30.0,
    paymentMethods = paymentMethods
)

// Suspend function
lifecycleScope.launch {
    try {
        val paymentMethodsList = gr4vy.paymentMethods.list(request)
        println("Found ${paymentMethodsList.data.items.size} payment methods")
    } catch (error: Gr4vyError) {
        println("Error fetching payment methods: $error")
    }
}

// Callback version
gr4vy.paymentMethods.list(request) { result ->
    when {
        result.isSuccess -> {
            val paymentMethodsList = result.getOrNull()
            println("Found ${paymentMethodsList?.data?.items?.size} payment methods")
        }
        result.isFailure -> {
            println("Error fetching payment methods: ${result.exceptionOrNull()}")
        }
    }
}
```

## 3D Secure Authentication

### Overview

The SDK provides support for 3D Secure (3DS) authentication, and handles flows automatically. 

**Authentication Flows:**

1. **Frictionless Flow**: Authentication completes in the background without user interaction
2. **Challenge Flow**: User is presented with an authentication challenge (e.g., entering an OTP code)

**Transaction Status Codes:**

The authentication result includes a transaction status code that indicates the outcome.

### Screenshots and screen sharing

In production, the 3DS SDK protects the challenge screen: screenshots, screen recording and screen mirroring show it blank, to protect cardholder data. In sandbox, which only uses test cards, this SDK lets the challenge screen and its loading screen be captured, so you can record, demo and mirror test payments.

### Customizing the 3DS UI

You can customize the appearance of the 3DS challenge screen to match your app's design. The SDK supports separate customizations for light and dark modes.

**Example: Basic Customization**

```kotlin
// Create toolbar customization
val toolbar = Gr4vyThreeDSToolbarCustomization(
    textFontName = "sans-serif-medium",
    textFontSize = 17,
    textColorHex = "#FFFFFF",
    backgroundColorHex = "#007AFF",
    headerText = "Secure Verification",
    buttonText = "Cancel"
)

// Create button customizations
val submitButton = Gr4vyThreeDSButtonCustomization(
    textFontSize = 16,
    textColorHex = "#FFFFFF",
    backgroundColorHex = "#007AFF",
    cornerRadius = 8
)

val cancelButton = Gr4vyThreeDSButtonCustomization(
    textFontSize = 16,
    textColorHex = "#007AFF",
    backgroundColorHex = "#F0F0F0",
    cornerRadius = 8
)

// Create label customization
val label = Gr4vyThreeDSLabelCustomization(
    textFontSize = 14,
    textColorHex = "#333333",
    headingTextFontSize = 18,
    headingTextColorHex = "#000000"
)

// Create text box customization
val textBox = Gr4vyThreeDSTextBoxCustomization(
    textFontSize = 16,
    textColorHex = "#000000",
    borderWidth = 1,
    borderColorHex = "#CCCCCC",
    cornerRadius = 4
)

// Combine into UI customization
val uiCustomization = Gr4vyThreeDSUiCustomization(
    label = label,
    toolbar = toolbar,
    textBox = textBox,
    buttons = mapOf(
        Gr4vyThreeDSButtonType.SUBMIT to submitButton,
        Gr4vyThreeDSButtonType.CANCEL to cancelButton
    )
)

// Use with tokenization
val result = gr4vy.tokenize(
    checkoutSessionId = "session_123",
    cardData = cardData,
    activity = this@PaymentActivity,
    authenticate = true,
    uiCustomization = Gr4vyThreeDSUiCustomizationMap(default = uiCustomization)
)
```

**Example: Light and Dark Mode Support**

```kotlin
// Light mode customization
val lightCustomization = Gr4vyThreeDSUiCustomization(
    label = Gr4vyThreeDSLabelCustomization(
        textColorHex = "#333333",
        headingTextColorHex = "#000000"
    ),
    toolbar = Gr4vyThreeDSToolbarCustomization(
        textColorHex = "#000000",
        backgroundColorHex = "#F8F8F8"
    ),
    view = Gr4vyThreeDSViewCustomization(
        challengeViewBackgroundColorHex = "#FFFFFF",
        progressViewBackgroundColorHex = "#F0F0F0"
    )
)

// Dark mode customization
val darkCustomization = Gr4vyThreeDSUiCustomization(
    label = Gr4vyThreeDSLabelCustomization(
        textColorHex = "#E0E0E0",
        headingTextColorHex = "#FFFFFF"
    ),
    toolbar = Gr4vyThreeDSToolbarCustomization(
        textColorHex = "#FFFFFF",
        backgroundColorHex = "#1C1C1E"
    ),
    view = Gr4vyThreeDSViewCustomization(
        challengeViewBackgroundColorHex = "#000000",
        progressViewBackgroundColorHex = "#1C1C1E"
    )
)

// Create customization map with both modes
val customizations = Gr4vyThreeDSUiCustomizationMap(
    default = lightCustomization,
    dark = darkCustomization
)

// Use with tokenization
val result = gr4vy.tokenize(
    checkoutSessionId = "session_123",
    cardData = cardData,
    activity = this@PaymentActivity,
    authenticate = true,
    uiCustomization = customizations
)
```

**Available Customization Options:**

- **Toolbar**: Header text, button text, colors, and fonts
- **Labels**: Body text and heading styles
- **Buttons**: Individual styling for different button types (submit, cancel, next, etc.)
- **Text Boxes**: Input field styling including borders and corner radius
- **View**: Background colors for the challenge and progress views

All color values should be provided as hexadecimal strings (e.g., `"#007AFF"`).

<!-- Start Error Handling [errors] -->
## Error Handling

By default, an API error will throw a `Gr4vyError` exception. The SDK provides error handling with specific error types. They are:

| Error Type                | Description              |
| ------------------------- | ------------------------ |
| `InvalidGr4vyId`         | Invalid Gr4vy ID provided |
| `BadURL`                 | Invalid URL construction |
| `HttpError`              | HTTP request failed      |
| `NetworkError`           | Network connectivity issues |
| `DecodingError`          | JSON decoding failed     |
| `ThreeDSError`           | 3D Secure authentication error |
| `UiContextError`         | Activity context required for 3DS UI |
| `TokenizeInProgress`     | A 3DS `tokenize` is already running for this checkout session |

### Upgrading to 2.0.0

2.0.0 adds `Gr4vyError.TokenizeInProgress`. If your app has an exhaustive `when` over `Gr4vyError` without an `else`, add a branch for it, or the app won't compile. The error means a 3DS `tokenize` is already running for this checkout session; the call already running still returns its result, so you can ignore this one.

### Cancellation

Since 2.0.1, a call whose coroutine scope is cancelled ends with a `CancellationException`, not a `Gr4vyError`. The example below catches only `Gr4vyError`, so the cancellation reaches the coroutine as it should. If your code also has a `catch (e: Exception)` around an SDK call, rethrow `CancellationException` before it, or a cancellation shows up as a failure:

```kotlin
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    // Handle other failures
}
```

### Example

```kotlin
import com.gr4vy.sdk.*

lifecycleScope.launch {
    try {
        val paymentOptions = gr4vy.paymentOptions.list(request)
        // Handle success
    } catch (error: Gr4vyError) {
        when (error) {
            is Gr4vyError.InvalidGr4vyId -> {
                println("Invalid Gr4vy ID provided")
            }
            is Gr4vyError.BadURL -> {
                println("Invalid URL: ${error.url}")
            }
            is Gr4vyError.HttpError -> {
                println("HTTP ${error.statusCode}: ${error.errorMessage ?: "Unknown error"}")
                // Access detailed error information
                if (error.hasDetails()) {
                    println("Detailed errors: ${error.getDetailedErrorMessage()}")
                }
            }
            is Gr4vyError.NetworkError -> {
                println("Network error: ${error.exception.message}")
            }
            is Gr4vyError.DecodingError -> {
                println("Decoding error: ${error.errorMessage}")
            }
            is Gr4vyError.ThreeDSError -> {
                println("3D Secure authentication error: ${error.message}")
            }
            is Gr4vyError.UiContextError -> {
                println("UI context error (Activity required): ${error.message}")
            }
            is Gr4vyError.TokenizeInProgress -> {
                println("3DS tokenize already in progress for this checkout session")
            }
        }
    }
}
```
<!-- End Error Handling [errors] -->

<!-- Start Server Selection [server] -->
## Server Selection

### Select Server by Name

You can override the default server globally using the `server` parameter when initializing the SDK client instance. The selected server will then be used as the default for API calls to Gr4vy. Available configurations:

| Name         | Server                               | Description |
| ------------ | ------------------------------------ | ----------- |
| `SANDBOX`    | `https://api.sandbox.{id}.gr4vy.app` | Sandbox environment |
| `PRODUCTION` | `https://api.{id}.gr4vy.app`         | Production environment |

#### Example

```kotlin
import com.gr4vy.sdk.*

val gr4vy = Gr4vy(
    gr4vyId = "example",
    token = "your_jwt_token",
    merchantId = "default",
    server = Gr4vyServer.PRODUCTION, // Use production environment
    debugMode = false
)
```
<!-- End Server Selection [server] -->

<!-- Start Debugging [debug] -->
## Debugging

### Debug Mode

You can set up the SDK to log more about each request. To turn it on, enable `debugMode` when initializing the SDK:

```kotlin
val gr4vy = Gr4vy(
    gr4vyId = "example",
    token = "your_jwt_token",
    merchantId = "default",
    server = Gr4vyServer.SANDBOX,
    debugMode = true // Enable debug logging
)
```

The SDK logs to logcat under the tag `Gr4vySDK`. Each request's method and URL, and the 3DS steps, are logged whether or not debug mode is on. Debug mode adds each response's status and, for an error, a short summary of Gr4vy's error response (code, message, and which field it's about). The SDK doesn't log request or response bodies or headers. If an error response isn't JSON, such as a proxy's HTML page, its body becomes the returned error's message, but it isn't logged.

Example output:
```
I Gr4vySDK: [NETWORK] PUT https://api.sandbox.example.gr4vy.app/checkout/sessions/{id}/fields
I Gr4vySDK: [NETWORK] Response: 204 (no content)
I Gr4vySDK: [NETWORK] GET https://api.sandbox.example.gr4vy.app/checkout/sessions/{id}/three-d-secure-version?preferredScheme=foo
I Gr4vySDK: [NETWORK] Response: 400
D Gr4vySDK: bad_request: Request failed validation (query preferredScheme: Input should be ...)
```

**WARNING**: Use this only for temporary debugging. URLs, including their query values, are logged, so don't leave it on in production.
<!-- End Debugging [debug] -->

## Memory Management

The SDK includes built-in memory management for sensitive payment data to enhance security:

```kotlin
// Sensitive card data is automatically tracked and cleaned up
val cardData = Gr4vyCardData(
    paymentMethod = Gr4vyPaymentMethod.Card(
        number = "4111111111111111",
        expirationDate = "12/25",
        securityCode = "123"
    )
)

// The SDK automatically disposes of sensitive data after use
// You can also manually trigger cleanup
gr4vy.dispose() // Cleans up all tracked sensitive data

// Or dispose specific objects
cardData.dispose()
```

> **Security Note**: The SDK automatically attempts to overwrite sensitive string data in memory when objects are disposed. Always call `dispose()` when finished with the SDK to ensure proper cleanup.

## Support

- **Documentation**: [https://docs.gr4vy.com](https://docs.gr4vy.com)
- **Issues**: [GitHub Issues](https://github.com/gr4vy/gr4vy-kotlin/issues)
- **Email**: mobile@gr4vy.com

## License

This project is provided as-is under the [LICENSE](LICENSE).