package com.eliasmeyer.spai.core.domain.model.transferencia.eventos

import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import java.math.BigDecimal
import java.time.Instant
import java.util.*

/** Base dos eventos do agregado [Transferencia]. */
sealed class TransferenciaEvento(
    val eventoId: UUID,
    val transferenciaId: UUID,
    val carteiraOrigemId: UUID,
    val carteiraDestinoId: UUID,
    val valor: BigDecimal,
    val ocorridoEm: Instant
) : DomainEvent {

    override fun eventId(): UUID = eventoId

    override fun aggregateType(): String = Transferencia::class.java.simpleName

    override fun aggregateId(): UUID = transferenciaId

    override fun occurredOn(): Instant = ocorridoEm

    override fun toString(): String =
        "${javaClass.simpleName}(eventoId=$eventoId, transferenciaId=$transferenciaId, " +
                "origem=$carteiraOrigemId, destino=$carteiraDestinoId, valor=$valor, ocorridoEm=$ocorridoEm)"
}
