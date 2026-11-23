package com.eliasmeyer.spai.app.adapter.persistence

import com.eliasmeyer.spai.core.domain.model.carteira.Carteira
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFactory
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.carteira.TipoConta
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import com.eliasmeyer.spai.core.domain.ports.out.carteira.CarteiraOutputPort
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class JdbcCarteiraRepository(private val jdbc: JdbcClient) : CarteiraOutputPort {

    private companion object {
        const val SELECT = """
            SELECT c.id, c.usuario_id, c.tipo_conta, c.saldo_disponivel, c.saldo_reservado, c.atualizada_em
              FROM carteiras c
        """

        val MAPPER = RowMapper { rs, _ ->
            CarteiraFactory.reconstituir(
                carteiraId = CarteiraId(rs.getUuid("id")),
                usuarioId = UsuarioId(rs.getUuid("usuario_id")),
                tipoConta = TipoConta.valueOf(rs.getString("tipo_conta")),
                saldoDisponivel = Dinheiro(rs.getBigDecimal("saldo_disponivel")),
                saldoReservado = Dinheiro(rs.getBigDecimal("saldo_reservado")),
                ultimaAtualizacao = rs.getInstant("atualizada_em")
            )
        }
    }

    override fun findByUsuarioCodigo(codigo: Long): Carteira? =
        findByUsuarioCodigo(codigo, lock = false)

    override fun findByUsuarioCodigoForUpdate(codigo: Long): Carteira? =
        findByUsuarioCodigo(codigo, lock = true)

    /**
     * Bloqueia as carteiras uma a uma, sempre na mesma ordem (por id). Duas transações
     * que precisem das mesmas carteiras nunca ficam esperando uma pela outra (sem deadlock).
     */
    fun lockAllById(ids: Collection<CarteiraId>): Map<CarteiraId, Carteira> =
        ids.toSortedSet().associateWith { id ->
            jdbc.sql("$SELECT WHERE c.id = :id FOR UPDATE")
                .param("id", id.identifier())
                .query(MAPPER)
                .optional()
                .orElseThrow { IllegalStateException("Carteira ${id.asString()} não encontrada") }
        }

    override fun save(carteira: Carteira) {
        val updated = jdbc.sql(
            """
            UPDATE carteiras
               SET saldo_disponivel = :disponivel,
                   saldo_reservado  = :reservado,
                   atualizada_em    = :atualizadaEm
             WHERE id = :id
            """
        )
            .param("disponivel", carteira.saldoDisponivel.value)
            .param("reservado", carteira.saldoReservado.value)
            .param("atualizadaEm", carteira.ultimaAtualizacao.toDb())
            .param("id", carteira.carteiraId.identifier())
            .update()

        check(updated == 1) { "Carteira ${carteira.carteiraId.asString()} não encontrada para atualização" }
    }

    private fun findByUsuarioCodigo(codigo: Long, lock: Boolean): Carteira? =
        jdbc.sql(
            """
            $SELECT
              JOIN usuarios u ON u.id = c.usuario_id
             WHERE u.codigo = :codigo
            ${if (lock) "FOR UPDATE OF c" else ""}
            """
        )
            .param("codigo", codigo)
            .query(MAPPER)
            .optional()
            .orElse(null)
}
