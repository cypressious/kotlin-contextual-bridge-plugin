package demo

data class Order(val id: Int, val items: List<String>, val total: Money)

// These functions use the generated bridges: `toJson()`, `eur`, `usd`, `+` and `inCurrency` are member extensions of
// `JsonWriter` and `ExchangeRates`, available here through the context parameters.

context(_: ExchangeRates)
fun total(): Money = 10.eur + 5.5.usd + 2.money()

context(_: ExchangeRates, _: JsonWriter)
fun orderJson(order: Order): String = mapOf(
    "id" to order.id,
    "items" to order.items,
    "total" to order.total.toString(),
    "totalUsd" to (order.total inCurrency "USD").toString(),
).toJson()

fun main() {
    val rates = ExchangeRates(mapOf("EUR" to 1.0, "USD" to 1.1))
    val json = JsonWriter(indent = "  ")

    // Bring the instances into scope as context arguments; the bridges call the members on them.
    context(rates, json) {
        val order = Order(id = 42, items = listOf("book", "pen \"deluxe\""), total = total())
        println(orderJson(order))
    }
}
