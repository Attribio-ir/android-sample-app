package ir.attribio.sample

import androidx.annotation.DrawableRes
import java.util.Locale

data class Product(
    val id: String,
    val name: String,
    val category: String,
    val priceCents: Int,
    val description: String,
    @DrawableRes val image: Int,
)

val CATALOG: List<Product> = listOf(
    Product("tumbler", "Commuter tumbler", "Drinkware", 2800, "A reusable insulated tumbler for the daily commute.", R.drawable.tumbler),
    Product("tote", "Everyday tote", "Carry", 1800, "A versatile canvas tote with space for your essentials.", R.drawable.tote),
    Product("notebook", "Studio notebook", "Stationery", 1400, "A hardcover notebook for ideas, plans and small moments.", R.drawable.notebook),
    Product("headphones", "Quiet headphones", "Tech", 6400, "Comfortable wireless headphones for work and travel.", R.drawable.headphones),
)

fun cartTotal(quantities: IntArray): Int {
    return CATALOG.indices.sumOf { index -> CATALOG[index].priceCents * quantities[index] }
}

fun takeOrder(quantities: IntArray): Int? {
    // Clear the cart synchronously before tracking or opening the receipt.
    // A repeated tap with the same cart cannot submit a second purchase.
    val total: Int = cartTotal(quantities)
    if (total == 0) {
        return null
    }
    quantities.fill(0)
    return total
}

fun money(cents: Int): String {
    return String.format(Locale.US, "$%.2f", cents / 100.0)
}
