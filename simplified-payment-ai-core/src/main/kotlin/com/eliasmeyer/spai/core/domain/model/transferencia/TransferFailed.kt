package com.eliasmeyer.spai.core.domain.model.transferencia

/** Estado final: nenhuma transição é permitida. */
data object TransferFailed : TransferenciaState {

    override val status = TransferenciaStatus.FAIL
}
