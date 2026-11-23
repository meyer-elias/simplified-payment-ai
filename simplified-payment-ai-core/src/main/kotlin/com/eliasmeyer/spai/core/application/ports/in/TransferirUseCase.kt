package com.eliasmeyer.spai.core.application.ports.`in`

import java.math.BigDecimal

interface TransferirUseCase {

    fun transferir(command: TransferirCommand): TransferenciaResultado
}

/** @param pagador e @param recebedor são os códigos públicos dos usuários (`payer`/`payee`). */
data class TransferirCommand(
    val valor: BigDecimal,
    val pagador: Long,
    val recebedor: Long
)
