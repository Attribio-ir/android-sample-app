package ir.attribio.sample

import android.app.Application
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.edit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.attribio.sdk.Attribio
import com.attribio.sdk.AttribioConfig
import com.attribio.sdk.GooglePlayInstallReferrerDetails
import com.attribio.sdk.LogLevel
import com.attribio.sdk.OnGooglePlayInstallReferrerReadListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CALLBACK_TIMEOUT_MILLIS: Long = 30_000L

class SampleApplication : Application() {
    private val mainHandler: Handler = Handler(Looper.getMainLooper())
    private lateinit var preferences: SharedPreferences
    private var referrerRequest: Int = 0
    private var advertisingIdRequest: Int = 0
    private val history: MutableList<String> = mutableStateListOf()
    val logs: List<String> get() = history

    var offline: Boolean by mutableStateOf(BuildConfig.OFFLINE_DEMO)
        private set
    var enabled: Boolean? by mutableStateOf(null)
        private set
    var version: String by mutableStateOf("Reading…")
        private set
    var advertisingIdStatus: String by mutableStateOf("Not checked")
        private set
    var referrerStatus: String by mutableStateOf("Not checked")
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = getSharedPreferences("sample_settings", MODE_PRIVATE)
        offline = BuildConfig.OFFLINE_DEMO || preferences.getBoolean("offline", false)
        // Pause before initialization, so the first-open package is queued offline too.
        if (offline) {
            Attribio.switchToOfflineMode()
        }
        val config: AttribioConfig = AttribioConfig(
            this, BuildConfig.ATTRIBIO_APP_ID, AttribioConfig.ENVIRONMENT_SANDBOX,
        )
        // Sandbox still targets the real collector. Live builds are for isolated test apps.
        config.setLogLevel(LogLevel.WARN)
        config.setOnSessionTrackingSucceededListener {
            record("Callback", "First-session transport succeeded")
        }
        config.setOnSessionTrackingFailedListener { response ->
            record("Callback", "Session transport failed; retry=${response.willRetry}")
        }
        // Initialize once per process. The SDK observes Activity lifecycle automatically.
        Attribio.initSdk(config)
        record("Requested", "Initialize SDK; ${if (offline) "offline" else "online"}")
        refreshState()
    }

    fun record(kind: String, action: String): Unit {
        // Only fixed action labels and sanitized SDK results enter this history.
        mainHandler.post {
            val timestamp: String = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date())
            history.add(0, "$timestamp  [$kind] $action")
            Log.i("AttribioSample", "[$kind] $action")
            if (history.size > 100) {
                history.removeAt(history.lastIndex)
            }
        }
    }

    fun refreshState(): Unit {
        Attribio.getSdkVersion { sdkVersion ->
            mainHandler.post {
                version = sdkVersion
                record("Callback", "SDK version: $sdkVersion")
            }
        }
        Attribio.isEnabled(this) { isEnabled ->
            mainHandler.post {
                enabled = isEnabled
                record("Callback", "SDK enabled: $isEnabled")
            }
        }
    }

    fun setTrackingEnabled(value: Boolean): Unit {
        enabled = null
        if (value) {
            Attribio.enable()
        } else {
            Attribio.disable()
        }
        record("Requested", if (value) "Enable SDK" else "Disable SDK")
        refreshState()
    }

    fun setSendingPaused(value: Boolean): Unit {
        if (BuildConfig.OFFLINE_DEMO && !value) {
            return
        }
        offline = value
        preferences.edit { putBoolean("offline", value) }
        if (value) {
            Attribio.switchToOfflineMode()
        } else {
            Attribio.switchBackToOnlineMode()
        }
        record("Requested", if (value) "Pause sending" else "Resume sending")
    }

    fun checkAdvertisingId(): Unit {
        advertisingIdStatus = "Reading…"
        val request: Int = ++advertisingIdRequest
        mainHandler.postDelayed({
            if (request == advertisingIdRequest && advertisingIdStatus == "Reading…") {
                advertisingIdStatus = "No callback yet — retry if needed"
                record("Observed", "Advertising ID callback timed out")
            }
        }, CALLBACK_TIMEOUT_MILLIS)
        Attribio.getGoogleAdId(this) { id ->
            mainHandler.post {
                if (request != advertisingIdRequest) {
                    return@post
                }
                advertisingIdStatus = if (id.isNullOrBlank() || id == "00000000-0000-0000-0000-000000000000") {
                    "Unavailable or restricted"
                } else {
                    "Available (redacted)"
                }
                record("Callback", "Google advertising ID: $advertisingIdStatus")
            }
        }
    }

    fun checkPlayReferrer(): Unit {
        referrerStatus = "Reading…"
        val request: Int = ++referrerRequest
        mainHandler.postDelayed({
            if (request == referrerRequest && referrerStatus == "Reading…") {
                referrerStatus = "No callback yet — retry if needed"
                record("Observed", "Play install referrer callback timed out")
            }
        }, CALLBACK_TIMEOUT_MILLIS)
        Attribio.getGooglePlayInstallReferrer(this, object : OnGooglePlayInstallReferrerReadListener {
            override fun onInstallReferrerRead(details: GooglePlayInstallReferrerDetails?): Unit {
                mainHandler.post {
                    if (request != referrerRequest) {
                        return@post
                    }
                    referrerStatus = if (details?.installReferrer.isNullOrBlank()) {
                        "No referrer returned"
                    } else {
                        "Available (redacted)"
                    }
                    record("Callback", "Play install referrer: $referrerStatus")
                }
            }

            override fun onFail(message: String?): Unit {
                mainHandler.post {
                    if (request != referrerRequest) {
                        return@post
                    }
                    referrerStatus = "Unavailable (Play Store or install source)"
                    record("Callback", "Play install referrer unavailable")
                }
            }
        })
    }

    fun clearHistory(): Unit {
        history.clear()
    }
}
