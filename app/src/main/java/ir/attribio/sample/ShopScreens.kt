package ir.attribio.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun CatalogScreen(
    modifier: Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    gridState: LazyGridState,
    onProduct: (Int) -> Unit,
    onSearch: (String) -> Unit,
): Unit {
    val focusManager: FocusManager = LocalFocusManager.current
    val visible: List<Int> = CATALOG.indices.filter { index ->
        CATALOG[index].name.contains(query, ignoreCase = true) || CATALOG[index].category.contains(query, ignoreCase = true)
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(144.dp),
        state = gridState,
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Everyday essentials", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Explore the catalog and try a purchase to see how Attribio measures an app journey.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Find a product") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query); focusManager.clearFocus() }),
                    )
                    Button(onClick = { onSearch(query); focusManager.clearFocus() }) { Text("Search") }
                }
                Text("${visible.size} ${if (visible.size == 1) "product" else "products"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(visible.size) { position ->
            val index: Int = visible[position]
            val product: Product = CATALOG[index]
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onProduct(index) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                ProductImage(product, Modifier.fillMaxWidth().aspectRatio(1f))
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(product.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(money(product.priceCents), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (visible.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = { onQueryChange("") }) { Text("Clear search") }
            }
        }
    }
}

@Composable
fun ProductImage(product: Product, modifier: Modifier): Unit {
    Image(painterResource(product.image), contentDescription = product.name, modifier = modifier, contentScale = ContentScale.Crop)
}

@Composable
fun ProductScreen(product: Product, modifier: Modifier, onBack: () -> Unit, onAdd: () -> Unit): Unit {
    val configuration = LocalConfiguration.current
    val imageSize = if (configuration.screenWidthDp < 360 || configuration.fontScale > 1.2f) 160.dp else 220.dp
    Column(modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack) { Text("‹ Back to shop") }
            ProductImage(product, Modifier.align(Alignment.CenterHorizontally).size(imageSize).clip(MaterialTheme.shapes.large))
            Text(product.category, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            Text(product.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(money(product.priceCents), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(product.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add to cart") }
    }
}

@Composable
fun CartScreen(
    quantities: IntArray,
    modifier: Modifier,
    onQuantity: (Int, Int) -> Unit,
    onBrowse: () -> Unit,
    onCheckout: () -> Unit,
): Unit {
    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Your cart", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (quantities.sum() == 0) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Your cart is empty", style = MaterialTheme.typography.titleLarge)
                    Text("Choose an item from the shop to try a simulated checkout.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onBrowse) { Text("Browse products") }
                }
            }
        } else {
            CATALOG.indices.filter { quantities[it] > 0 }.forEach { index ->
                val product: Product = CATALOG[index]
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProductImage(product, Modifier.size(82.dp).clip(MaterialTheme.shapes.medium))
                    Column(Modifier.weight(1f)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(money(product.priceCents), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onQuantity(index, -1) }, modifier = Modifier.semantics { contentDescription = "Remove one ${product.name}" }) { Text("−", style = MaterialTheme.typography.titleLarge) }
                            Text("${quantities[index]}")
                            TextButton(onClick = { onQuantity(index, 1) }, enabled = quantities[index] < 99, modifier = Modifier.semantics { contentDescription = "Add one ${product.name}" }) { Text("+", style = MaterialTheme.typography.titleLarge) }
                        }
                    }
                    Text(money(product.priceCents * quantities[index]), fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleLarge)
                Text(money(cartTotal(quantities)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text("This is a simulated checkout. No payment or personal information is required.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onCheckout, Modifier.fillMaxWidth()) { Text("Complete purchase") }
            OutlinedButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) { Text("Continue shopping") }
        }
    }
}
