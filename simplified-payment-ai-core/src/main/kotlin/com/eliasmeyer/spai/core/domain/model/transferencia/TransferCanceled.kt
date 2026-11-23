package com.eliasmeyer.spai.core.domain.model.transferencia

/** Estado final: nenhuma transição é permitida. */
data object TransferCanceled : TransferenciaState {

    override val status = TransferenciaStatus.CANCEL
}
