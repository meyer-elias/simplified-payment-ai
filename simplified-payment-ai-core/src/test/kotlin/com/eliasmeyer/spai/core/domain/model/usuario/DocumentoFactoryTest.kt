package com.eliasmeyer.spai.core.domain.model.usuario

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class DocumentoFactoryTest {

    @Test
    @DisplayName("11 dígitos (com ou sem máscara) devem gerar CPF")
    fun shouldCreateCpf() {
        val doc = DocumentoFactory.make("529.982.247-25")

        assertIs<Cpf>(doc)
        assertEquals("52998224725", doc.rawNumero)
    }

    @Test
    @DisplayName("14 dígitos (com ou sem máscara) devem gerar CNPJ")
    fun shouldCreateCnpj() {
        val doc = DocumentoFactory.make("11.222.333/0001-81")

        assertIs<Cnpj>(doc)
        assertEquals("11222333000181", doc.rawNumero)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", "abc", "123456789012", "123456789012345"])
    @DisplayName("Deve rejeitar documento vazio ou com tamanho inválido")
    fun shouldRejectInvalid(numero: String) {
        assertFailsWith<IllegalArgumentException> { DocumentoFactory.make(numero) }
    }
}
