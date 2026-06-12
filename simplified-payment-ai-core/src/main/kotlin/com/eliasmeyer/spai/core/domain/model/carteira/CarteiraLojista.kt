package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import java.time.OffsetDateTime

class CarteiraLojista : Carteira {
    internal constructor(
        usuarioId: UsuarioId,
        saldoInicialDisponivel: Dinheiro
    ) : super(
        usuarioId,
        saldoInicialDisponivel,
        TipoConta.LOJISTA
    )

    internal constructor(
        carteiraId: CarteiraId,
        usuarioId: UsuarioId,
        saldoDisponivel: Dinheiro,
        dinheiroReservado: Dinheiro,
        dataUltimaAtualizacao: OffsetDateTime
    ) : super(
        carteiraId, usuarioId, saldoDisponivel, dinheiroReservado,
        TipoConta.LOJISTA, dataUltimaAtualizacao
    )
}