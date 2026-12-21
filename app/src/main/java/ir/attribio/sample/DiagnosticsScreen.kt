package ir.attribio.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attribio.sdk.Attribio

@Composable
fun DiagnosticsScreen(sample: SampleApplication, modifier: Modifier): Unit {
    val clipboard: ClipboardManager = LocalClipboardManager.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("SDK diagnostics", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Exercise the SDK and inspect the local results. Verify live events in your Attribio dashboard.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        DiagnosticSection("Tracking controls") {
            val tracking: String = sample.enabled?.let { if (it) "Enabled" else "Disabled" } ?: "Reading…"
            val sending: String = if (sample.offline) "Paused" else "Online"
            val configuration = LocalConfiguration.current
            if (configuration.screenWidthDp < 360 || configuration.fontScale > 1.2f) {
                DiagnosticValue("SDK version", sample.version)
                DiagnosticValue("Tracking", tracking)
                DiagnosticValue("Sending", sending)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DiagnosticValue("SDK version", sample.version, Modifier.weight(1.3f))
                    DiagnosticValue("Tracking", tracking, Modifier.weight(1f))
                    DiagnosticValue("Sending", sending, Modifier.weight(1f))
                }
            }
            TextButton(onClick = { sample.refreshState() }) { Text("Refresh SDK state") }
            Text("Disable tracking to prevent new business events. Pause sending to queue events for later delivery.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { sample.setTrackingEnabled(false) }, enabled = sample.enabled == true, modifier = Modifier.weight(1f)) { Text("Disable SDK") }
                Button(onClick = { sample.setTrackingEnabled(true) }, enabled = sample.enabled == false, modifier = Modifier.weight(1f)) { Text("Enable SDK") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { sample.setSendingPaused(true) }, enabled = !sample.offline, modifier = Modifier.weight(1f)) { Text("Pause sending") }
                Button(onClick = { sample.setSendingPaused(false) }, enabled = sample.offline && !BuildConfig.OFFLINE_DEMO, modifier = Modifier.weight(1f)) { Text("Resume sending") }
            }
            if (BuildConfig.OFFLINE_DEMO) {
                Text("Offline demo queues synthetic events. Resume sending is disabled.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        DiagnosticSection("Send test actions") {
            OutlinedButton(onClick = {
                Attribio.trackPageView("sample_manual_page")
                sample.record("Requested", "Manual page view")
            }, modifier = Modifier.fillMaxWidth()) { Text("Track manual page") }
            OutlinedButton(onClick = {
                Attribio.trackCustomEvent(BuildConfig.ATTRIBIO_EVENT_ID)
                sample.record("Requested", "Custom event: test purchase")
            }, modifier = Modifier.fillMaxWidth()) { Text("Track custom event") }
            OutlinedButton(onClick = {
                Attribio.trackAnalyticsEvent(BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID, mapOf("screen" to "diagnostics", "action" to "test"))
                sample.record("Requested", "Structured analytics: diagnostic test")
            }, enabled = BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Track structured analytics") }
            if (BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID.isEmpty()) {
                Text("Configure an analytics tag UUID to exercise structured analytics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DiagnosticSection("Configuration") {
            DiagnosticValue("App package", BuildConfig.APPLICATION_ID)
            DiagnosticValue("App ID", if (BuildConfig.OFFLINE_DEMO) "Synthetic" else "Configured (redacted)")
            DiagnosticValue("Purchase event", "Configured")
            DiagnosticValue("Cart event", if (BuildConfig.ATTRIBIO_CART_EVENT_ID.isNotEmpty()) "Configured" else "Optional — not configured")
            DiagnosticValue("Analytics tag", if (BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID.isNotEmpty()) "Configured" else "Optional — not configured")
        }
        DiagnosticSection("Device signals") {
            DiagnosticValue("Google advertising ID", sample.advertisingIdStatus)
            OutlinedButton(onClick = { sample.checkAdvertisingId() }, enabled = sample.advertisingIdStatus != "Reading…", modifier = Modifier.fillMaxWidth()) { Text("Check advertising ID") }
            DiagnosticValue("Play install referrer", sample.referrerStatus)
            OutlinedButton(onClick = { sample.checkPlayReferrer() }, enabled = sample.referrerStatus != "Reading…", modifier = Modifier.fillMaxWidth()) { Text("Check install referrer") }
            Text("Availability depends on device services, privacy settings and install source. Identifiers are redacted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DiagnosticSection("Activity log") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(sample.logs.joinToString("\n"))) }, enabled = sample.logs.isNotEmpty()) { Text("Copy log") }
                TextButton(onClick = { sample.clearHistory() }, enabled = sample.logs.isNotEmpty()) { Text("Clear log") }
            }
            Text("Requested = SDK method invoked. Observed = app lifecycle. Callback = a result from the SDK. These entries do not establish attribution or reporting.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (sample.logs.isEmpty()) {
                Text("No actions recorded")
            }
            sample.logs.forEach { entry ->
                HorizontalDivider()
                Text(entry, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DiagnosticSection(title: String, content: @Composable () -> Unit): Unit {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun DiagnosticValue(label: String, value: String, modifier: Modifier = Modifier): Unit {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
