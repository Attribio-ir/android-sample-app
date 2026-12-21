package ir.attribio.sample

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attribio.sdk.Attribio

class MainActivity : ComponentActivity() {
    private val sample: SampleApplication get() = application as SampleApplication

    override fun onCreate(savedInstanceState: Bundle?): Unit {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { ShopApp() } }
    }

    override fun onResume(): Unit {
        super.onResume()
        sample.record("Observed", "Shop Activity resumed; SDK observes Activity lifecycle")
    }

    @Composable
    private fun ShopApp(): Unit {
        var route: String by rememberSaveable { mutableStateOf("shop") }
        var productIndex: Int by rememberSaveable { mutableIntStateOf(0) }
        var quantities: IntArray by rememberSaveable { mutableStateOf(IntArray(CATALOG.size)) }
        var query: String by rememberSaveable { mutableStateOf("") }
        val catalogState: LazyGridState = rememberLazyGridState()

        fun navigate(destination: String): Unit {
            if (route == destination) {
                return
            }
            route = destination
            // Compose destinations need explicit tracking. Only call on a navigation action,
            // so recomposition, rotation and the initial automatically tracked Activity do not duplicate it.
            Attribio.trackPageView("sample_$destination")
            sample.record("Requested", "Page view: $destination")
        }

        fun analytics(action: String, fields: Map<String, String>): Unit {
            if (BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID.isNotEmpty()) {
                Attribio.trackAnalyticsEvent(BuildConfig.ATTRIBIO_ANALYTICS_TAG_ID, fields + ("action" to action))
                sample.record("Requested", "Structured analytics: $action")
            }
        }

        fun addToCart(index: Int): Unit {
            val updated: IntArray = quantities.copyOf()
            if (updated[index] >= 99) {
                return
            }
            updated[index] += 1
            quantities = updated
            if (BuildConfig.ATTRIBIO_CART_EVENT_ID.isNotEmpty()) {
                Attribio.trackCustomEvent(BuildConfig.ATTRIBIO_CART_EVENT_ID)
                sample.record("Requested", "Custom event: add to cart")
            }
            analytics("add_to_cart", mapOf("product_id" to CATALOG[index].id))
            navigate("cart")
        }

        BackHandler(enabled = route != "shop") { navigate("shop") }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ShopHeader(sample.offline) },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf("shop" to "Shop", "cart" to "Cart", "diagnostics" to "Diagnostics").forEach { (destination, label) ->
                        NavigationBarItem(
                            selected = route == destination || (destination == "shop" && route == "product"),
                            onClick = { navigate(destination) },
                            icon = {
                                Icon(when (destination) {
                                    "shop" -> Icons.Outlined.Home
                                    "cart" -> Icons.Outlined.ShoppingCart
                                    else -> Icons.Outlined.Settings
                                }, contentDescription = null)
                            },
                            label = { Text(if (destination == "cart" && quantities.sum() > 0) "Cart (${quantities.sum()})" else label) },
                        )
                    }
                }
            },
        ) { padding: PaddingValues ->
            val contentModifier: Modifier = Modifier.fillMaxSize().padding(padding)
            when (route) {
                "shop" -> CatalogScreen(
                    contentModifier,
                    query = query,
                    onQueryChange = { query = it },
                    gridState = catalogState,
                    onProduct = { index ->
                        productIndex = index
                        navigate("product")
                        analytics("view_product", mapOf("product_id" to CATALOG[index].id))
                    },
                    onSearch = { query -> analytics("search", mapOf("query_length" to query.length.toString())) },
                )
                "product" -> ProductScreen(CATALOG[productIndex], contentModifier, { navigate("shop") }, { addToCart(productIndex) })
                "cart" -> CartScreen(
                    quantities = quantities,
                    modifier = contentModifier,
                    onQuantity = { index, delta ->
                        val updated: IntArray = quantities.copyOf()
                        updated[index] = (updated[index] + delta).coerceIn(0, 99)
                        quantities = updated
                    },
                    onBrowse = { navigate("shop") },
                    onCheckout = {
                        val total: Int? = takeOrder(quantities)
                        if (total != null) {
                            quantities = quantities.copyOf()
                            // Trigger the registered conversion only after a successful simulated checkout.
                            Attribio.trackCustomEvent(BuildConfig.ATTRIBIO_EVENT_ID)
                            sample.record("Requested", "Custom event: purchase")
                            analytics("checkout", mapOf("total_cents" to total.toString(), "currency" to "USD"))
                            startActivity(Intent(this, ReceiptActivity::class.java).putExtra("total_cents", total))
                        }
                    },
                )
                "diagnostics" -> DiagnosticsScreen(sample, contentModifier)
            }
        }
    }
}

@Composable
fun ShopHeader(offline: Boolean): Unit {
    Surface(modifier = Modifier.statusBarsPadding(), color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("attribio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Sample Shop", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ModeBadge(offline)
        }
    }
}

@Composable
fun ModeBadge(offline: Boolean): Unit {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
        Text(
            if (BuildConfig.OFFLINE_DEMO) "Offline demo" else if (offline) "Sending paused" else "Live test",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
