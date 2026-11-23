package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import java.time.Instant

class CarteiraLojista : Carteira {
    internal constructor(
        usuarioId: UsuarioId,
        saldoInicialDisponivel: Dinheiro
    ) : super(
        usuarioId,
        saldoInicialDisponivel,
        TipoConta.LOJISTA
    )

    /** Reconstitui uma carteira já existente (ex.: carregada do banco). */
    internal constructor(
        carteiraId: CarteiraId,
        usuarioId: UsuarioId,
        saldoDisponivel: Dinheiro,
        dinheiroReservado: Dinheiro,
        dataUltimaAtualizacao: Instant
    ) : super(
        carteiraId, usuarioId, saldoDisponivel, dinheiroReservado,
        TipoConta.LOJISTA, dataUltimaAtualizacao
    )
}
