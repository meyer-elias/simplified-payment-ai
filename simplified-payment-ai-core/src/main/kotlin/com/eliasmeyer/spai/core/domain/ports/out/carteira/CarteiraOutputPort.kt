package com.eliasmeyer.spai.core.domain.ports.out.carteira

import com.eliasmeyer.spai.core.domain.model.carteira.Carteira

interface CarteiraOutputPort {

    /** Carteira do usuário identificado pelo código público (o `payer`/`payee` da API). */
    fun findByUsuarioCodigo(codigo: Long): Carteira?

    /**
     * Igual a [findByUsuarioCodigo], mas bloqueia a carteira até o fim da transação
     * (pessimistic lock), evitando gasto duplo em transferências concorrentes.
     */
    fun findByUsuarioCodigoForUpdate(codigo: Long): Carteira?

    fun save(carteira: Carteira)
}
