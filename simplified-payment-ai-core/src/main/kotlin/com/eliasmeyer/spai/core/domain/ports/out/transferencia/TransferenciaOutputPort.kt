package com.eliasmeyer.spai.core.domain.ports.out.transferencia

import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaId

interface TransferenciaOutputPort {

    fun save(transferencia: Transferencia)

    /**
     * Carrega a transferência e as duas carteiras bloqueadas até o fim da transação.
     * As carteiras devem ser bloqueadas sempre na mesma ordem para evitar deadlock.
     */
    fun findByIdForUpdate(id: TransferenciaId): Transferencia?
}
