package com.eliasmeyer.spai.app.adapter.persistence

import com.eliasmeyer.spai.core.application.ports.`in`.TransferenciaResultado
import com.eliasmeyer.spai.core.application.ports.out.TransferenciaQueryPort
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.*

@Repository
class JdbcTransferenciaQuery(private val jdbc: JdbcClient) : TransferenciaQueryPort {

    override fun buscar(id: UUID): TransferenciaResultado? =
        jdbc.sql(
            """
            SELECT t.id, t.status, t.valor, uo.codigo AS pagador, ud.codigo AS recebedor, t.atualizada_em
              FROM transferencias t
              JOIN carteiras co ON co.id = t.carteira_origem_id
              JOIN usuarios  uo ON uo.id = co.usuario_id
              JOIN carteiras cd ON cd.id = t.carteira_destino_id
              JOIN usuarios  ud ON ud.id = cd.usuario_id
             WHERE t.id = :id
            """
        )
            .param("id", id)
            .query { rs, _ ->
                TransferenciaResultado(
                    id = rs.getUuid("id"),
                    status = TransferenciaStatus.valueOf(rs.getString("status")),
                    valor = rs.getBigDecimal("valor"),
                    pagador = rs.getLong("pagador"),
                    recebedor = rs.getLong("recebedor"),
                    atualizadaEm = rs.getInstant("atualizada_em")
                )
            }
            .optional()
            .orElse(null)
}
