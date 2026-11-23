package com.eliasmeyer.spai.core.domain.model.carteira

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DinheiroTest {

    @Test
    @DisplayName("Deve normalizar o valor para 2 casas decimais")
    fun shouldNormalizeScale() {
        assertEquals(BigDecimal("10.00"), Dinheiro.fromString("10").value)
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource("10.005, 10.00", "10.015, 10.02", "10.0051, 10.01", "0.004, 0.00")
    @DisplayName("Deve arredondar com HALF_EVEN (arredondamento bancário)")
    fun shouldRoundHalfEven(entrada: String, esperado: String) {
        assertEquals(BigDecimal(esperado), Dinheiro.fromString(entrada).value)
    }

    @Test
    @DisplayName("Valores iguais com escalas diferentes devem ser iguais e ter o mesmo hash")
    fun shouldBeEqualRegardlessOfScale() {
        val a = Dinheiro(BigDecimal("10.0"))
        val b = Dinheiro(BigDecimal("10.00"))

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    @DisplayName("Não deve permitir valor negativo")
    fun shouldRejectNegative() {
        assertFailsWith<IllegalArgumentException> { Dinheiro.fromString("-0.01") }
    }

    @Test
    @DisplayName("Subtração que resulta em valor negativo deve falhar")
    fun shouldRejectNegativeSubtraction() {
        assertFailsWith<IllegalArgumentException> {
            Dinheiro.fromString("1.00") - Dinheiro.fromString("1.01")
        }
    }

    @Test
    @DisplayName("Deve somar e subtrair sem alterar as instâncias originais")
    fun shouldBeImmutable() {
        val dez = Dinheiro.fromString("10.00")
        val tres = Dinheiro.fromString("3.50")

        assertEquals(Dinheiro.fromString("13.50"), dez + tres)
        assertEquals(Dinheiro.fromString("6.50"), dez - tres)
        assertEquals(Dinheiro.fromString("10.00"), dez)
    }

    @Test
    @DisplayName("Deve comparar valores corretamente")
    fun shouldCompare() {
        val um = Dinheiro.fromString("1")
        val dois = Dinheiro.fromString("2")

        assertTrue(dois.isGreaterThan(um))
        assertTrue(um.isLessThan(dois))
        assertTrue(um.isGreaterThanOrEqualTo(Dinheiro.fromString("1.00")))
        assertTrue(um.isLessThanOrEqualTo(Dinheiro.fromString("1.00")))
        assertFalse(um.isGreaterThan(um))
        assertTrue(um < dois)
    }

    @Test
    @DisplayName("Deve identificar valor zero")
    fun shouldDetectZero() {
        assertTrue(Dinheiro.zero().isZero())
        assertTrue(Dinheiro.fromString("0.001").isZero())
        assertFalse(Dinheiro.fromString("0.01").isZero())
    }
}
