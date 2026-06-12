package com.eliasmeyer.spai.core.domain.model.usuario

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CnpjTest {

    @Test
    @DisplayName("Deve criar um CNPJ válido com sucesso")
    fun shouldCreateValidCnpj() {
        // CNPJ válido: 11.222.333/0001-81
        val cnpjValido = "11222333000181"

        val cnpj: Documento = Cnpj(cnpjValido)

        Assertions.assertNotNull(cnpj)
        assertEquals("11.222.333/0001-81", cnpj.getNumero())
    }

    @Test
    @DisplayName("Deve formatar CNPJ corretamente")
    fun shouldFormatCnpjCorrectly() {
        // CNPJ válido: 11.444.777/0001-61
        val cnpjValido = "11444777000161"

        val cnpj = Cnpj(cnpjValido)

        assertEquals("11.444.777/0001-61", cnpj.getNumero())
    }

    @Test
    @DisplayName("Deve lançar exceção para CNPJ com dígito verificador inválido")
    fun shouldThrowExceptionForInvalidCheckDigit() {
        // CNPJ com dígito verificador errado
        val cnpjInvalido = "11222333000182"

        val exception = Assertions.assertThrows(
            IllegalArgumentException::class.java,
            Executable { Cnpj(cnpjInvalido) },
            "Deveria lançar IllegalArgumentException"
        )

        assertTrue(exception.message!!.contains("CNPJ inválido"))
        assertTrue(exception.message!!.contains("dígitos verificadores"))
    }

    @ParameterizedTest
    @ValueSource(
        strings = ["00000000000000", "11111111111111", "22222222222222", "33333333333333", "44444444444444", "55555555555555", "66666666666666", "77777777777777", "88888888888888", "99999999999999"
        ]
    )
    @DisplayName("Deve rejeitar CNPJ com todos os dígitos iguais")
    fun shouldRejectCnpjWithAllEqualDigits(cnpjComDigitosIguais: String) {

        // Captura a exceção de forma simplificada
        val exception = assertFailsWith<IllegalArgumentException> {
            Cnpj(cnpjComDigitosIguais)
        }

        assertTrue(exception.message!!.contains("CNPJ inválido"))
    }

    @ParameterizedTest
    @ValueSource(
        strings = ["", "123", "12345678901", "123456789012345"
        ]
    )
    @DisplayName("Deve lançar exceção para CNPJ com comprimento incorreto")
    fun shouldThrowExceptionForInvalidLength(cnpjComTamanhoInvalido: String) {

        val exception = assertFailsWith<IllegalArgumentException> {
            Cnpj(cnpjComTamanhoInvalido)
        }

        assertTrue(exception.message!!.contains("CNPJ inválido"))
    }

    @Test
    @DisplayName("Deve lançar exceção para CNPJ com caracteres não numéricos")
    fun shouldThrowExceptionForNonNumericCnpj() {

        val exception = assertFailsWith<IllegalArgumentException> {
            Cnpj("1122233300018a")
        }
        assertTrue(exception.message!!.contains("CNPJ inválido"))
    }

    @Test
    @DisplayName("Dois CNPJs iguais devem ser equivalentes")
    fun shouldBeEqualForSameCnpj() {
        val cnpjValido = "11222333000181"
        val cnpj1 = Cnpj(cnpjValido)
        val cnpj2 = Cnpj(cnpjValido)

        Assertions.assertEquals(cnpj1, cnpj2)
    }

    @Test
    @DisplayName("Dois CNPJs diferentes não devem ser equivalentes")
    fun shouldNotBeEqualForDifferentCnpj() {
        val cnpj1 = Cnpj("11222333000181")
        val cnpj2 = Cnpj("11444777000161")

        Assertions.assertNotEquals(cnpj1, cnpj2)
    }

    @Test
    @DisplayName("CNPJs iguais devem ter o mesmo hash code")
    fun shouldHaveSameHashCodeForEqualCnpj() {
        val cnpjValido = "11222333000181"
        val cnpj1 = Cnpj(cnpjValido)
        val cnpj2 = Cnpj(cnpjValido)

        assertEquals(cnpj1.hashCode(), cnpj2.hashCode())
    }

    @Test
    @DisplayName("Deve retornar string representativa do objeto")
    fun shouldReturnStringRepresentation() {
        val cnpj = Cnpj("11222333000181")
        val toString = cnpj.toString()

        println(toString)

        assertTrue(toString.contains("Cnpj"))
        assertTrue(toString.contains("11222333000181"))
    }

    @Test
    @DisplayName("Deve validar CNPJ com dígito verificador correto")
    fun shouldValidateCheckDigitCorrectly() {
        // CNPJ válido onde o primeiro dígito verificador é 8
        val cnpjValido = "11222333000181"

        val cnpj = Cnpj(cnpjValido)
        Assertions.assertNotNull(cnpj)
    }

    @Test
    @DisplayName("Deve rejeitar CNPJ com primeiro dígito verificador incorreto")
    fun shouldRejectCnpjWithInvalidFirstCheckDigit() {
        // Alterando o primeiro dígito verificador
        val exception = assertFailsWith<IllegalArgumentException> {
            Cnpj("11222333000191")
        }
        assertTrue(exception.message!!.contains("CNPJ inválido"))
    }

    @Test
    @DisplayName("Deve rejeitar CNPJ com segundo dígito verificador incorreto")
    fun shouldRejectCnpjWithInvalidSecondCheckDigit() {
        // Alterando o segundo dígito verificador
        val exception = assertFailsWith<IllegalArgumentException> {
            Cnpj("11222333000182")
        }
        assertTrue(exception.message!!.contains("CNPJ inválido"))
    }

    @Test
    @DisplayName("CNPJ não deve ser igual a objeto de tipo diferente")
    fun shouldNotBeEqualToOtherTypes() {
        val cnpj = Cnpj("11222333000181")

        Assertions.assertNotEquals("11222333000181", cnpj)
        Assertions.assertNotEquals(11222333000181L, cnpj)
        Assertions.assertNotEquals(null, cnpj)
    }
}