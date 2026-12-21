package ir.attribio.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class ReceiptActivity : ComponentActivity() {
    private val sample: SampleApplication get() = application as SampleApplication

    override fun onCreate(savedInstanceState: Bundle?): Unit {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val total: Int = intent.getIntExtra("total_cents", 0)
        // The SDK tracks this Activity automatically. There is no manual page-view call here.
        setContent {
            SampleTheme {
                Scaffold(topBar = { ShopHeader(sample.offline) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                            Text("✓", Modifier.padding(horizontal = 24.dp, vertical = 13.dp), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Order complete", Modifier.padding(top = 24.dp), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text(money(total), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineMedium)
                        Text("The simulated purchase invoked the conversion API. This receipt is a separate Activity, so its page view is automatic.", Modifier.padding(vertical = 20.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text("Back to cart") }
                    }
                }
            }
        }
    }

    override fun onResume(): Unit {
        super.onResume()
        sample.record("Observed", "Receipt Activity resumed; SDK observes Activity lifecycle")
    }
}
