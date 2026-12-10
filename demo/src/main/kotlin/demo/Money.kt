package demo

import de.rakhman.contextualbridge.ContextualBridge
import kotlin.math.roundToLong

data class Money(val cents: Long, val currency: String) {
    override fun toString() = "%d.%02d %s".format(cents / 100, cents % 100, currency)
}

/** Exchange rates relative to EUR. Member extensions with a default value, an operator and an infix function. */
@ContextualBridge
class ExchangeRates(private val rates: Map<String, Double>) {
    // Only called through the generated bridges, which the IDE doesn't count as usages.
    @Suppress("unused")
    val Number.eur: Money get() = money("EUR")
    @Suppress("unused")
    val Number.usd: Money get() = money("USD")

    fun Number.money(currency: String = "EUR"): Money = Money((toDouble() * 100).roundToLong(), currency)

    infix fun Money.inCurrency(currency: String): Money =
        Money((cents / rates.getValue(this.currency) * rates.getValue(currency)).roundToLong(), currency)

    operator fun Money.plus(other: Money): Money = Money(cents + (other inCurrency currency).cents, currency)
}
