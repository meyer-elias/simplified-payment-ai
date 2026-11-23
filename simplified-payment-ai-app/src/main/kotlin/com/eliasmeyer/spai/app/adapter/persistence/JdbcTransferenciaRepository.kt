package com.eliasmeyer.spai.app.adapter.persistence

import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaId
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaStatus
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaOutputPort
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant

@Repository
class JdbcTransferenciaRepository(
    private val jdbc: JdbcClient,
    private val carteiras: JdbcCarteiraRepository
) : TransferenciaOutputPort {

    private data class Linha(
        val id: TransferenciaId,
        val origem: CarteiraId,
        val destino: CarteiraId,
        val valor: BigDecimal,
        val status: TransferenciaStatus,
        val atualizadaEm: Instant
    )

    override fun save(transferencia: Transferencia) {
        jdbc.sql(
            """
            INSERT INTO transferencias
                   (id, carteira_origem_id, carteira_destino_id, valor, status, criada_em, atualizada_em)
            VALUES (:id, :origem, :destino, :valor, :status, :instante, :instante)
            ON CONFLICT (id) DO UPDATE
               SET status        = EXCLUDED.status,
                   atualizada_em = EXCLUDED.atualizada_em
            """
        )
            .param("id", transferencia.id.identifier())
            .param("origem", transferencia.payerWallet.carteiraId.identifier())
            .param("destino", transferencia.receiverWallet.carteiraId.identifier())
            .param("valor", transferencia.amount.value)
            .param("status", transferencia.status.name)
            .param("instante", transferencia.instantAt.toDb())
            .update()
    }

    override fun findByIdForUpdate(id: TransferenciaId): Transferencia? {
        val linha = jdbc.sql(
            """
            SELECT id, carteira_origem_id, carteira_destino_id, valor, status, atualizada_em
              FROM transferencias
             WHERE id = :id
               FOR UPDATE
            """
        )
            .param("id", id.identifier())
            .query { rs, _ ->
                Linha(
                    id = TransferenciaId(rs.getUuid("id")),
                    origem = CarteiraId(rs.getUuid("carteira_origem_id")),
                    destino = CarteiraId(rs.getUuid("carteira_destino_id")),
                    valor = rs.getBigDecimal("valor"),
                    status = TransferenciaStatus.valueOf(rs.getString("status")),
                    atualizadaEm = rs.getInstant("atualizada_em")
                )
            }
            .optional()
            .orElse(null) ?: return null

        val bloqueadas = carteiras.lockAllById(listOf(linha.origem, linha.destino))

        return Transferencia.reconstituir(
            id = linha.id,
            payerWallet = bloqueadas.getValue(linha.origem),
            receiverWallet = bloqueadas.getValue(linha.destino),
            amount = Dinheiro(linha.valor),
            status = linha.status,
            instantAt = linha.atualizadaEm
        )
    }
}
