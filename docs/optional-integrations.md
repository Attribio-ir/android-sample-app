# Optional Android integrations

[Back to the sample README](../README.md)

## OAID (devices that support it)

The optional `ir.attribio:android-sdk-oaid:1.0.0` adapter uses the same core. Add it to the app dependencies and choose **one** compatible reader. For HMS, add Huawei's official Maven repository `https://developer.huawei.com/repo/` to `dependencyResolutionManagement.repositories` and `implementation 'com.huawei.hms:ads-identifier:3.4.56.300'` to the app module. For MSA, use a vendor-authorized compatible MSA 2.0.0 AAR and the app/signing-specific certificate in `src/main/assets/<applicationId>.cert.pem`. MSA includes Huawei identifier classes, so avoid including both readers. Do not commit vendor certificates or AARs. See [the official OAID instructions](https://attribio.ir/docs/en/sdk/android#oaid).

Before `Attribio.initSdk` in your Application:

```kotlin
import com.attribio.sdk.oaid.AttribioOaid

// Inside Application.onCreate(), before initialization:
AttribioOaid.readOaid(this)
```

`AttribioOaid.doNotReadOaid()` disables future reads. The core prefers GAID and falls back to OAID if available. Use a supported physical device and matching vendor settings/signing. An emulator or no-reader build can verify graceful fallback, but cannot establish vendor-device OAID availability. The default sample build has no vendor reader dependency.

## Android web content

For an app hosting a Trusted Web Activity, the public core includes `Attribio.appendAdvertisingIds(context, uriBuilder, timeoutMs)`. Append identifiers only to a trusted launch origin you control. Run it as described in the official [Android web integration guide](https://attribio.ir/docs/en/sdk/android-web) and account for the timeout. The embedded WebView bridge and JavaScript bundle are a separate pilot integration requiring matching preview artifacts from Attribio. The standalone sample uses the published native core independently of those pilot packages. In an isolated local exercise you can call the helper from a worker with `Uri.parse("https://example.invalid/").buildUpon()` and inspect only the presence of the `attribio_gaid` or `attribio_oaid` parameters; never open that test URI or print the appended values.

## Optional first-session delay and background sending

For an app that needs to finish local setup before the SDK starts its first session, on a fresh install configure `config.enableFirstSessionDelay()` before `Attribio.initSdk(config)`. Once your setup is finished, call `Attribio.endFirstSessionDelay()` exactly once. The SDK holds its initialization and queued API actions until that call on a fresh state. Exercise this with the offline demo after clearing only its disposable application data; choose a deterministic end condition. A pending delay is process-local and is different from the persistent offline event queue.

For an app that needs to continue sending while its Activity is in the background, opt in with `config.enableSendingInBackground()` before initializing. Exercise it with an isolated live build and network reconnection while backgrounded; Android process and background-execution restrictions still apply.

## Privacy

Make initialization and identifier collection consistent with your own app's user choices. `enable`, `disable` and `isEnabled` control and inspect local tracking. Offline mode pauses sending while events queue. The app does not infer regulatory compliance or server-side deletion from local SDK configuration. The inherited `gdprForgetMe` method marks local SDK state as forgotten; the current sender does not issue a deletion request. Contact Attribio support for the applicable deletion workflow.
