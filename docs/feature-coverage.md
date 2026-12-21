# Android SDK exercise coverage

The sample consumes the published Android SDK 1.0.0. The offline demo provides a credential-free regression fixture for the customer-facing native API.

| Capability | Public API or SDK mechanism | Where to exercise | Verification and limitations |
| --- | --- | --- | --- |
| Initialization | `Attribio.initSdk`, `AttribioConfig` | `SampleApplication` | Build property validation, SDK version and local state callbacks. App package must match its registered test app. |
| Install and lifecycle | Automatic on first foreground | Fresh demo/live launch | Debug queue contains session marker. Live first-open event and acquisition report. Reinstalling the same device may not be a new acquisition. |
| Activity tracking | Automatic Activity lifecycle | Shop and receipt | Receipt and main Activity view markers in debug queue; report page views. |
| Compose/Fragment screens | `trackPageView` | Product/cart/diagnostics navigation, manual control | Stable named screen markers in queue and live raw events. Automatic base Activity views are separate. |
| Custom conversion | `trackCustomEvent` | Simulated purchase, optional cart event and test control | Unit test guards repeat checkout; custom UUID marker and event reports. Registered IDs required. |
| Structured analytics | `trackAnalyticsEvent` | Search, product, cart, checkout and diagnostic action | String fields stored in raw analytics; excluded from acquisition/event attribution reports. Dedicated test analytics tag required. |
| Enable/disable | `enable`, `disable`, `isEnabled` | Tracking controls | Debug test verifies disabled SDK creates no new manual-page package. Enabled state is read via callback. |
| Pause/resume | `switchToOfflineMode`, `switchBackToOnlineMode` | Tracking controls | Default demo remains paused and uses a synthetic configuration. Live pause persists through process restart in the sample and resume drains queued requests. |
| Temporary network loss | Persistent SDK package queue and retry | Disconnect/reconnect a live test device | A queued event can survive offline or a process restart. No public queue count or per-event receipt getter. |
| First-session delay | `enableFirstSessionDelay`, `endFirstSessionDelay` | [Optional first-session delay](optional-integrations.md#optional-first-session-delay-and-background-sending) | Fresh offline exercise verified no initial session package until delay ended. The delay is process-local. |
| Background delivery configuration | `enableSendingInBackground` | Optional Application configuration | Allows sending when backgrounded; actual delivery also depends on Android process/network availability. |
| Version and enabled state | `getSdkVersion`, `isEnabled` | Diagnostics | Callback reports SDK state. |
| Session result | `setOnSessionTrackingSucceededListener`, `setOnSessionTrackingFailedListener` | Diagnostics log | Session success is an HTTP transport result. No server attribution payload is returned by the current sender. |
| Google advertising ID | `getGoogleAdId` | Device signals | Read availability only. Requires compatible Google Play Services and device/privacy settings. |
| Google Play referrer | `getGooglePlayInstallReferrer` | Device signals | Success/failure or delayed-result display. Meaningful referrer requires a compatible Play install source. |
| Organic and campaign attribution | Server-side reporting | [Dashboard exercise](../README.md#verify-acquisition-and-conversions) | Isolated fresh identities, a valid campaign click and processing delays. Verify campaign/source in reports. |
| OAID | Optional `AttribioOaid.readOaid`, `doNotReadOaid` | [OAID instructions](optional-integrations.md#oaid-devices-that-support-it) | Public adapter plus authorized HMS/MSA reader. Actual identification needs supported hardware and valid vendor settings. |
| Android hybrid integration | `appendAdvertisingIds`; separate WebView pilot | [Android web content](optional-integrations.md#android-web-content) | Native helper confirmed GAID availability on the test emulator with an unopened URI builder. Trusted launch origin only; WebView needs the matching pilot bridge/bundle. |
| Privacy and configuration | Lifecycle, tracking controls and log environment | [Privacy](optional-integrations.md#privacy) | Local state controls. Sandbox uses the same collector. Local forgotten state is not a server deletion result. |
| Minified release | SDK consumer rules, app R8 build | Signed demo release | Build and exercise on a test device; debug-only `run-as` checks apply to debug APK. |

Retained legacy features such as attribution/adid getters, event receipts, deferred deep-link responses, remote triggers and uninstall delivery depend on transport support that the current core collector does not provide. Their presence in the public API is not evidence that the full feature works. This sample demonstrates the active measurement path and documents the boundaries. See the [README](../README.md) for all integration exercises.
