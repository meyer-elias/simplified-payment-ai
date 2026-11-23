package com.eliasmeyer.spai.core.domain.model.transferencia

/** Estado final: nenhuma transição é permitida. */
data object TransferDone : TransferenciaState {

    override val status = TransferenciaStatus.DONE
}
