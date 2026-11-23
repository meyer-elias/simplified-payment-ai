package com.eliasmeyer.spai.core.application.service

import com.eliasmeyer.spai.core.application.exception.TransferenciaNaoEncontradaException
import com.eliasmeyer.spai.core.application.ports.`in`.ConsultarTransferenciaUseCase
import com.eliasmeyer.spai.core.application.ports.`in`.TransferenciaResultado
import com.eliasmeyer.spai.core.application.ports.out.TransferenciaQueryPort
import java.util.*

class ConsultarTransferenciaService(
    private val query: TransferenciaQueryPort
) : ConsultarTransferenciaUseCase {

    override fun buscar(id: UUID): TransferenciaResultado =
        query.buscar(id) ?: throw TransferenciaNaoEncontradaException("Transferência $id não encontrada")
}
