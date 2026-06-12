package com.eliasmeyer.spai.core.domain.model.carteira

import java.math.BigDecimal
import java.math.RoundingMode

data class Dinheiro(val amount: BigDecimal) :
    Comparable<Dinheiro> {

    val value: BigDecimal = amount.setScale(2, RoundingMode.HALF_EVEN)

    companion object {
        fun fromString(value: String): Dinheiro {
            return Dinheiro(
                BigDecimal(value)
            )
        }

        fun zero(): Dinheiro {
            return Dinheiro(BigDecimal.ZERO)
        }
    }

    init {
        require(value >= BigDecimal.ZERO) { "O valor do dinheiro deve ser maior ou igual a zero" }
    }

    operator fun plus(other: Dinheiro): Dinheiro {
        return Dinheiro(
            this.value.add(
                other.value
            )
        )
    }

    operator fun minus(other: Dinheiro): Dinheiro {
        return Dinheiro(
            this.value.subtract(
                other.value
            )
        )
    }

    fun isGreaterThan(other: Dinheiro): Boolean {
        return this.value > other.value
    }

    fun isGreaterThanOrEqualTo(other: Dinheiro): Boolean {
        return this.value >= other.value
    }

    fun isLessThanOrEqualTo(other: Dinheiro): Boolean {
        return this.value <= other.value
    }

    fun isLessThan(other: Dinheiro): Boolean {
        return this.value < other.value
    }

    override fun compareTo(other: Dinheiro): Int {
        return this.value.compareTo(other.value)
    }
}
