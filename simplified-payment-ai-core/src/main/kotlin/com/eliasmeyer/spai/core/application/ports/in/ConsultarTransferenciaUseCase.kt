package com.eliasmeyer.spai.core.application.ports.`in`

import java.util.*

interface ConsultarTransferenciaUseCase {

    /** @throws com.eliasmeyer.spai.core.application.exception.TransferenciaNaoEncontradaException */
    fun buscar(id: UUID): TransferenciaResultado
}
