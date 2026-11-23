package com.eliasmeyer.spai.core.domain.model.transferencia

/** Valor reservado na carteira do pagador, aguardando autorização. */
data object TransferBlocked : TransferenciaState {

    override val status = TransferenciaStatus.BLOCKED

    override fun done(transferencia: Transferencia) = transferencia.changeState(TransferDone)

    override fun cancel(transferencia: Transferencia) = transferencia.changeState(TransferCanceled)

    override fun fail(transferencia: Transferencia) = transferencia.changeState(TransferFailed)
}
