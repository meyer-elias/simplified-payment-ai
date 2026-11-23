package com.eliasmeyer.spai.core.domain.ports.out.transferencia

import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia

interface TransferenciaOutputPort {

    fun save(transferencia: Transferencia)
}
