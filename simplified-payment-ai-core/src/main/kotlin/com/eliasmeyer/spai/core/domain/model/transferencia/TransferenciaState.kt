package com.eliasmeyer.spai.core.domain.model.transferencia

import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferInvalidStateException

/**
 * State pattern da [Transferencia]. Cada estado decide quais transições são válidas.
 *
 * ```
 * CREATED --reserve--> BLOCKED --done-----> DONE
 *    |                    |------cancel---> CANCEL
 *    |                    '------fail-----> FAIL
 *    '-------fail-------------------------> FAIL
 * ```
 */
sealed interface TransferenciaState {

    val status: TransferenciaStatus

    fun reserve(transferencia: Transferencia): Unit = invalida("reservar")

    fun done(transferencia: Transferencia): Unit = invalida("concluir")

    fun cancel(transferencia: Transferencia): Unit = invalida("cancelar")

    fun fail(transferencia: Transferencia): Unit = invalida("falhar")

    private fun invalida(acao: String): Nothing =
        throw TransferInvalidStateException("Não é possível $acao uma transferência no estado $status")

    companion object {
        fun of(status: TransferenciaStatus): TransferenciaState = when (status) {
            TransferenciaStatus.CREATED -> TransferCreated
            TransferenciaStatus.BLOCKED -> TransferBlocked
            TransferenciaStatus.DONE -> TransferDone
            TransferenciaStatus.CANCEL -> TransferCanceled
            TransferenciaStatus.FAIL -> TransferFailed
        }
    }
}
