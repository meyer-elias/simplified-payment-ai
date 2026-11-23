package com.eliasmeyer.spai.core.domain.model.transferencia

data object TransferCreated : TransferenciaState {

    override val status = TransferenciaStatus.CREATED

    override fun reserve(transferencia: Transferencia) = transferencia.changeState(TransferBlocked)

    override fun fail(transferencia: Transferencia) = transferencia.changeState(TransferFailed)
}
