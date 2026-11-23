package com.eliasmeyer.spai.core.domain.shared.identifier

import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaId
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class IdTest {

    @Test
    @DisplayName("Ids do mesmo tipo e mesmo UUID devem ser iguais e ter o mesmo hash")
    fun shouldBeEqualForSameUuid() {
        val uuid = UUID.randomUUID()

        assertEquals(CarteiraId(uuid), CarteiraId(uuid.toString()))
        assertEquals(CarteiraId(uuid).hashCode(), CarteiraId(uuid).hashCode())
        assertEquals(TransferenciaId(uuid), TransferenciaId(uuid.toString()))
    }

    @Test
    @DisplayName("Ids de tipos diferentes não devem ser iguais mesmo com o mesmo UUID")
    fun shouldNotBeEqualForDifferentTypes() {
        val uuid = UUID.randomUUID()

        assertNotEquals<Any>(CarteiraId(uuid), UsuarioId(uuid))
    }

    @Test
    @DisplayName("Ids gerados devem ser únicos")
    fun shouldGenerateUniqueIds() {
        assertNotEquals(CarteiraId(), CarteiraId())
    }

    @Test
    @DisplayName("Deve expor o UUID e uma representação legível")
    fun shouldExposeIdentifier() {
        val uuid = UUID.randomUUID()
        val id = UsuarioId(uuid)

        assertEquals(uuid, id.identifier())
        assertEquals(uuid.toString(), id.asString())
        assertTrue(id.toString().contains("UsuarioId"))
    }
}
