package com.eliasmeyer.spai.core.domain.model.transferencia.eventos

import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import java.math.BigDecimal
import java.time.Instant
import java.util.*

class TransferenciaCanceladaEvento(
    eventoId: UUID,
    transferenciaId: UUID,
    carteiraOrigemId: UUID,
    carteiraDestinoId: UUID,
    valor: BigDecimal,
    ocorridoEm: Instant
) : TransferenciaEvento(eventoId, transferenciaId, carteiraOrigemId, carteiraDestinoId, valor, ocorridoEm) {

    constructor(transferencia: Transferencia) : this(
        UUID.randomUUID(),
        transferencia.id.identifier(),
        transferencia.payerWallet.carteiraId.identifier(),
        transferencia.receiverWallet.carteiraId.identifier(),
        transferencia.amount.value,
        Instant.now()
    )
}
