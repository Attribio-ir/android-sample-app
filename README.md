# Attribio Android Sample App

[Attribio](https://attribio.ir/) · [Android integration guide](https://attribio.ir/docs/en/sdk/android) · [Verification guide](https://attribio.ir/docs/en/verify) · [راهنمای شروع فارسی](docs/quick-start.fa.md)

Learn how to integrate the Attribio Android SDK in a real app journey. Sample Shop is a small Kotlin and Jetpack Compose application with a local catalog, cart, simulated checkout and diagnostics. Follow the integration in the source, then exercise it on an emulator without credentials or connect your own Attribio test app.

<p align="center">
  <img src="docs/images/demo.gif" width="440" alt="Offline sample shop purchase and SDK diagnostics walkthrough">
</p>

[Shop screenshot](docs/images/01-shop.webp) · [Receipt](docs/images/04-receipt.webp) · [Diagnostics](docs/images/05-diagnostics.webp)

## Quick start

Requirements:

- Android Studio with JDK 17 (or later compatible with Android Gradle Plugin 8.10.1).
- Android SDK Platform 36, Build Tools 35.0.0 and Platform Tools.
- An emulator or Android device, API 21 or later. Google Play Services is useful for advertising ID testing.

Clone this repository and open its root in Android Studio. Select the **demoDebug** variant and Run. Alternatively, from the project root:

```bash
./gradlew :app:assembleDemoDebug
adb devices -l
adb -s DEVICE_SERIAL install -r app/build/outputs/apk/demo/debug/app-demo-debug.apk
adb -s DEVICE_SERIAL shell am start -n ir.attribio.sample.offline/ir.attribio.sample.MainActivity
```

On Windows use `gradlew.bat`. Replace `DEVICE_SERIAL` with your device from `adb devices -l`.

The **Offline demo** is the default sample. It uses synthetic IDs and a separate Android application ID. The SDK is put offline before initialization, so event packages are queued locally and sending cannot be resumed from the demo UI. You can try the entire shop and diagnostics without registering an app. The SDK requires Internet permission to initialize and has its own crash reporter. For a fully disconnected exercise, also turn off the device's network.

## Find the integration code

| SDK operation | Source |
| --- | --- |
| Initialize once, configure the environment and read SDK state | [SampleApplication.kt](app/src/main/java/ir/attribio/sample/SampleApplication.kt) |
| Track named Compose screens, item analytics and completed purchases | [MainActivity.kt](app/src/main/java/ir/attribio/sample/MainActivity.kt) |
| Observe automatic Activity page views | [ReceiptActivity.kt](app/src/main/java/ir/attribio/sample/ReceiptActivity.kt) |
| Exercise manual events, tracking controls and redacted callbacks | [DiagnosticsScreen.kt](app/src/main/java/ir/attribio/sample/DiagnosticsScreen.kt) |

## Follow the shop journey

| Try in the app | SDK integration |
| --- | --- |
| Fresh launch | Automatic first open after initialization |
| Open a product | Manual `trackPageView` for a Compose destination and structured item analytics |
| Search | `trackAnalyticsEvent` with a synthetic action and query length |
| Add item to cart | Optional custom conversion plus structured analytics |
| Complete purchase | `trackCustomEvent` once on successful simulated checkout |
| Open receipt | Automatic Activity page view |
| Diagnostics | Explicit page, custom and structured events, state, version, sending controls and device signal availability |

Every product and order is simulated. The search event sends the length of the query. No actual payment, account or personal information is required.

## Connect your own test application

1. Sign in to the [Attribio panel](https://panel.attribio.ir/apps), create a dedicated test app and enter its Android application package. Copy the nine-character **App ID** from SDK setup.
2. In Custom events, create an event called Purchase and copy its UUID. If desired, create a separate Add to cart event. For structured analytics, create a separate Custom event named Sample analytics and use its UUID as the analytics tag. `trackAnalyticsEvent` produces a different signal from `trackCustomEvent`; contact Attribio support for access to structured raw analytics.
3. Copy the configuration entries from `local.properties.example` into the ignored `local.properties`. Keep an existing Android Studio `sdk.dir` entry. Fill in the actual values and uncomment them:

```properties
attribioPackageName=ir.example.testapp
attribioAppId=YOUR_APP_ID
attribioEventId=YOUR_PURCHASE_EVENT_UUID
# Optional:
# attribioAnalyticsTagId=YOUR_ANALYTICS_TAG_UUID
# attribioCartEventId=YOUR_ADD_TO_CART_EVENT_UUID
```

App ID must be nine alphanumeric characters; event identifiers must be UUIDs from the test app. The package must match its registered `applicationId`. The Kotlin code namespace stays `ir.attribio.sample`. Invalid or partial live configuration fails the Gradle build with a helpful message. Do not commit test IDs, local properties, certificates or signed APKs.

Sync Gradle, select **liveDebug** in Android Studio or build it directly:

```bash
./gradlew :app:assembleLiveDebug
adb -s DEVICE_SERIAL install -r app/build/outputs/apk/live/debug/app-live-debug.apk
adb -s DEVICE_SERIAL shell am start -n REGISTERED_PACKAGE/ir.attribio.sample.MainActivity
```

`REGISTERED_PACKAGE` is the package configured above. The live variant becomes available when the required properties are configured. You may instead supply them individually using `-PattribioPackageName=... -PattribioAppId=... -PattribioEventId=...`.

Live tests use `ENVIRONMENT_SANDBOX`, which enables diagnostic logging configuration. Both sandbox and production environments send attribution events to the same collector. Always use an isolated test app.

## Integrate the SDK in your own Android project

Your `settings.gradle` must allow `google()` and `mavenCentral()`. Add to the app module (Groovy):

```groovy
implementation 'ir.attribio:android-sdk:1.0.0'
implementation 'com.google.android.gms:play-services-ads-identifier:18.2.0'
// Optional dependency for the Google Play install referrer getter:
implementation 'com.android.installreferrer:installreferrer:2.2'
```

Initialize once in your `Application.onCreate()` using the App ID of the app you registered in Attribio:

```kotlin
import android.app.Application
import com.attribio.sdk.Attribio
import com.attribio.sdk.AttribioConfig

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val config = AttribioConfig(this, "YOUR_APP_ID", AttribioConfig.ENVIRONMENT_PRODUCTION)
        Attribio.initSdk(config)
    }
}
```

Declare `android:name=".MyApplication"` in the manifest's `application` element. If you already have an Application subclass, add the initialization to it. The SDK observes Activity lifecycle. The fresh first foreground generates first-open tracking; additional Activities and a return to a different Activity produce automatic page views. Same-Activity screens require explicit tracking:

```kotlin
// In the navigation action for a Fragment or Compose destination:
Attribio.trackPageView("product_details")

// After a confirmed purchase:
Attribio.trackCustomEvent("YOUR_PURCHASE_EVENT_UUID")

// Optional structured analytics, with a dedicated tag and non-personal fields:
Attribio.trackAnalyticsEvent("YOUR_ANALYTICS_TAG_UUID", mapOf("action" to "view_product", "product_id" to "tumbler"))
```

Do not call tracking from the body of a Compose function on every recomposition. In this sample, `MainActivity.navigate()` tracks each actual destination change. The initial shop Activity and the receipt Activity rely on automatic Activity tracking. A manual view uses a stable name that describes a destination. The SDK can emit a base Activity view and additional explicit screen views within that Activity.

`trackCustomEvent` records an app-defined conversion by UUID. Structured analytics is a separate raw-event signal with string fields. The current Attribio acquisition and event reports count first opens, page views and custom conversions; structured analytics is not included in attribution or those reports. Contact support for structured-data verification.

## Diagnostics exercises

Diagnostics shows the SDK version, enabled state, package, configuration availability, controls and time-stamped redacted activity history. Use Refresh SDK state to request the public version/enabled callbacks. IDs and referrer values are deliberately hidden. Copy or clear the in-app history as needed. The same sanitized action and callback messages are available with `adb logcat -s AttribioSample:I`. A delayed Play referrer callback is shown as pending after 30 seconds; you can try again.

| Exercise | Expected result |
| --- | --- |
| SDK state | Version `android1.0.0` and enabled state via SDK callbacks |
| Manual page | A request for `sample_manual_page` |
| Track custom event | A request for the registered test Purchase UUID |
| Structured analytics | A request containing the configured tag and fixed diagnostic fields |
| Disable SDK, trigger a page, enable SDK | Disabled SDK suppresses new business event tracking; an enabled-state callback confirms the state |
| Pause sending, trigger events, restart app | The SDK queues event packages to disk; the sample reapplies the chosen pause setting on process start |
| Resume sending in live variant | Pending events can be delivered to the collector |
| Check advertising ID | Availability or restricted/unavailable status from the SDK, with the identifier redacted |
| Check install referrer | Referrer availability or failure callback. A typical sideload may have no meaningful Play install referrer. |

There are three kinds of diagnostic entries. **Requested** records an SDK method invocation. **Observed** records the application's own lifecycle. **Callback** records a result supplied by the SDK. A session transport success callback indicates HTTP acceptance, not attribution. The version and enabled-state callbacks convey local state. UI entries do not prove any event reached the report. Queue size is deliberately not exposed through the UI because the core has no public queue-size API.

For debugging only on an isolated test device, follow [the official transport verification guide](https://attribio.ir/docs/en/verify#transport). The sample uses `LogLevel.WARN` by default, because debug SDK output may contain identifiers. If you temporarily enable SDK debug logging before initialization, share only redacted status lines, never complete Logcat output or request URLs. Sandbox is a logging environment and uses the real collector.

### Offline recovery and retry

Use a configured live test app. First note the current report count. In Diagnostics, Pause sending, request a manual page and custom conversion, force-stop and relaunch the same application. Verify Sending paused is shown. Resume sending and wait for processing. Disconnect network connectivity and repeat an event to exercise the SDK's persistent retry queue; restore the connection and return to the foreground. The SDK retries transient network errors, HTTP 408, 429 and server errors. Avoid clearing the app's data during this test, because it removes the queue.

The default offline demo never resumes sending. To inspect its serialized queue during local debug only, the ADB smoke test checks synthetic event markers with `run-as`. The queue is SDK-private implementation data and should never be read by production app code.

## Verify acquisition and conversions

In the [Attribio dashboard](https://panel.attribio.ir/apps), select your test application. Compare the Acquisition and Events report totals before and after the exercise. First-open tracking represents an app install after fresh first launch, not downloading the APK. For an organic exercise, install on a fresh test device identity without clicking a tracking link first. Launch, browse, complete a simulated purchase, and check one install and the expected events after processing.

For a campaign exercise, create a dedicated tracker in the app's panel. Configure the destination and use a supported ad-network integration to deliver a click carrying the test device's advertising ID before opening a fresh install. Networks supply advertising IDs in their tracking requests; simply pasting a bare tracking URL into a browser may be insufficient for matching. Use a distinct test device identity from the organic test, wait through the configured click-to-open validation interval, then install and launch. Check the acquisition report for the expected tracker/source, and the events report for subsequent page views and conversion. Scheduled validation, attribution and hourly reporting can take multiple hours. A collector HTTP 200 confirms transport only.

Current native sender does not return server-side attribution or deferred deep-link payloads. Some inherited API classes are retained, but this sample documents campaign verification via the dashboard. It does not expose unverified attribution or delivery callbacks as working features. Native navigation via Android intents is separate from campaign attribution.

## Optional integrations

See [optional Android integrations](docs/optional-integrations.md) for OAID, Android web content, first-session delay, background sending and privacy controls.

## Troubleshooting

| Issue | What to check |
| --- | --- |
| No live build variant | Valid matching package, App ID and purchase UUID are required. Sync Gradle after editing local properties. |
| No install in report | Fresh device identity, matching package/App ID, Internet connectivity, enabled state, live variant and processing delay. |
| Events missing | Registered event UUID and correct app. Verify transport and reporting separately. |
| Vendor ID unavailable | Device, installed services, advertising privacy settings and optional reader setup. |
| Install referrer unavailable | The device should have Google Play Store and a suitable Play install source. |
| Build failure | JDK 17+, API 36, Build Tools 35.0.0, AndroidX and access to Google/Maven Central. |
| Event count seems high | Check the difference between auto Activity and manual route views; each navigation should request its intended named screen once. |

For the complete exercise/API mapping, see [feature coverage](docs/feature-coverage.md).

## Structure and tests

- `SampleApplication.kt` initializes and configures the SDK, stores diagnostic history, and implements SDK controls.
- `MainActivity.kt` holds the shop navigation and tracking call sites. `ShopScreens.kt` contains Compose shopping UI.
- `ReceiptActivity.kt` is a real second Activity used to demonstrate lifecycle-based tracking.
- `DiagnosticsScreen.kt` contains the interactive test actions.
- `Catalog.kt` holds fictional products and pure cart/checkout logic.
- `tests/smoke.py` drives a disposable demo via ADB, checks API version, queue markers, disable/enable, navigation and restart persistence.

Run the same credential-free checks used by CI:

```bash
./gradlew :app:assembleDemoDebug :app:assembleDemoRelease :app:lintDemoDebug :app:testDemoDebugUnitTest
python3 tests/smoke.py --serial DEVICE_SERIAL --rotation
```

The smoke test installs the demo APK and clears **only** `ir.attribio.sample.offline` app data. It requires a working emulator or connected debug device, Python 3 and ADB. Use `--adb /path/to/adb` or `--apk /path/to/apk` if needed. `--rotation` exercises cart state across landscape and portrait on a disposable device. Use `--release` with an explicitly test-signed minified demo APK to verify UI behavior; Android's `run-as` queue checks require a debug build. The generated release APK is unsigned by default, and should be signed using Android's normal test or release signing process.

The sample pins Attribio SDK 1.0.0, AGP 8.10.1, Gradle 8.14, Kotlin 2.1.0, Compose BOM 2024.12.01 and targets API 36. For a future SDK regression test, pass `-PattribioSdkVersion=VERSION` and `--expected-version androidVERSION` to the build and smoke commands respectively, after checking API compatibility. CI builds both demo variants, runs lint and JVM tests with the Gradle build cache, and uploads the debug APK. The smoke test records UI lookup timings and saves test screenshots on failure. Build failures retain lint and JVM test reports. A separate Linux job with hardware-accelerated Android emulation runs the offline smoke test against that exact APK. Live tests are manual exercises with an isolated test application.

## License and support

The original sample is released under the [MIT License](LICENSE). The Gradle wrapper is Apache-2.0 licensed; see [third-party notices](third-party/NOTICE.md). Dependencies retain their original licenses. Product images are generated illustrations of fictional products.

For SDK integration support, see the [Attribio documentation](https://attribio.ir/docs/en), [SDK source](https://github.com/Attribio-ir/android_sdk) and [Attribio panel](https://panel.attribio.ir/).
