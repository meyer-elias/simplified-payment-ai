package com.eliasmeyer.spai.core.domain.model.usuario

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EmailNomeTest {

    @ParameterizedTest
    @ValueSource(strings = ["maria@email.com", "joao.silva+pix@empresa.com.br"])
    @DisplayName("Deve aceitar e-mails válidos")
    fun shouldAcceptValidEmail(endereco: String) {
        assertEquals(endereco, Email(endereco).address)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "maria", "maria@", "@email.com", "maria@email", "maria @email.com"])
    @DisplayName("Deve rejeitar e-mails inválidos")
    fun shouldRejectInvalidEmail(endereco: String) {
        assertFailsWith<IllegalArgumentException> { Email(endereco) }
    }

    @Test
    @DisplayName("Nome deve ter entre 3 e 200 caracteres")
    fun shouldValidateNameLength() {
        assertEquals("Ana", Nome("Ana").nome)
        Nome("a".repeat(200))

        assertFailsWith<IllegalArgumentException> { Nome("Al") }
        assertFailsWith<IllegalArgumentException> { Nome("a".repeat(201)) }
    }
}
