package com.eliasmeyer.spai.core.domain.model.usuario

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CpfTest {

    @ParameterizedTest
    @ValueSource(strings = ["52998224725", "11144477735"])
    @DisplayName("Deve aceitar CPF válido")
    fun shouldAcceptValidCpf(numero: String) {
        assertEquals(numero, Cpf(numero).rawNumero)
    }

    @Test
    @DisplayName("Deve formatar o CPF")
    fun shouldFormat() {
        assertEquals("529.982.247-25", Cpf("52998224725").getNumero())
    }

    @ParameterizedTest
    @ValueSource(strings = ["52998224715", "52998224726"])
    @DisplayName("Deve rejeitar CPF com dígito verificador inválido")
    fun shouldRejectInvalidCheckDigit(numero: String) {
        val ex = assertFailsWith<IllegalArgumentException> { Cpf(numero) }
        assertTrue(ex.message!!.contains("CPF inválido"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["00000000000", "11111111111", "99999999999"])
    @DisplayName("Deve rejeitar CPF com todos os dígitos iguais")
    fun shouldRejectRepeatedDigits(numero: String) {
        assertFailsWith<IllegalArgumentException> { Cpf(numero) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "123", "5299822472", "529982247250", "5299822472a", "529.982.247-25"])
    @DisplayName("Deve rejeitar CPF com tamanho ou caracteres inválidos (sem StringIndexOutOfBounds)")
    fun shouldRejectInvalidFormat(numero: String) {
        val ex = assertFailsWith<IllegalArgumentException> { Cpf(numero) }
        assertTrue(ex.message!!.contains("CPF inválido"))
    }

    @Test
    @DisplayName("Igualdade deve ser pelo número")
    fun shouldCompareByNumber() {
        assertEquals(Cpf("52998224725"), Cpf("52998224725"))
        assertEquals(Cpf("52998224725").hashCode(), Cpf("52998224725").hashCode())
        assertNotEquals(Cpf("52998224725"), Cpf("11144477735"))
    }
}
