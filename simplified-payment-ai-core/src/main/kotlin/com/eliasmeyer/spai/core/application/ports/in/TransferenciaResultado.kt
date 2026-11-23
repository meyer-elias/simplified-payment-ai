package com.eliasmeyer.spai.core.application.ports.`in`

import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaStatus
import java.math.BigDecimal
import java.time.Instant
import java.util.*

data class TransferenciaResultado(
    val id: UUID,
    val status: TransferenciaStatus,
    val valor: BigDecimal,
    val pagador: Long,
    val recebedor: Long,
    val atualizadaEm: Instant
)
