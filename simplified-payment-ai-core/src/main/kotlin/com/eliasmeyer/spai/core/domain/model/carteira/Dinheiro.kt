package com.eliasmeyer.spai.core.domain.model.carteira

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Value object monetário, sempre com 2 casas decimais e nunca negativo.
 *
 * Igualdade e hash são calculados sobre o valor já normalizado, então
 * `Dinheiro("10.0") == Dinheiro("10.00")`.
 */
class Dinheiro(amount: BigDecimal) : Comparable<Dinheiro> {

    val value: BigDecimal = amount.setScale(SCALE, RoundingMode.HALF_EVEN)

    companion object {
        private const val SCALE = 2

        fun fromString(value: String): Dinheiro = Dinheiro(BigDecimal(value))

        fun zero(): Dinheiro = Dinheiro(BigDecimal.ZERO)
    }

    init {
        require(value >= BigDecimal.ZERO) { "O valor do dinheiro deve ser maior ou igual a zero" }
    }

    operator fun plus(other: Dinheiro): Dinheiro = Dinheiro(value.add(other.value))

    operator fun minus(other: Dinheiro): Dinheiro = Dinheiro(value.subtract(other.value))

    fun isZero(): Boolean = value.signum() == 0

    fun isGreaterThan(other: Dinheiro): Boolean = this > other

    fun isGreaterThanOrEqualTo(other: Dinheiro): Boolean = this >= other

    fun isLessThan(other: Dinheiro): Boolean = this < other

    fun isLessThanOrEqualTo(other: Dinheiro): Boolean = this <= other

    override fun compareTo(other: Dinheiro): Int = value.compareTo(other.value)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Dinheiro) return false
        return value == other.value
    }

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = "Dinheiro($value)"
}
