package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.TipoUsuario
import com.eliasmeyer.spai.core.domain.model.usuario.Usuario
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import java.time.Instant

class CarteiraFactory private constructor() {

    companion object {
        fun create(usuario: Usuario, saldoInicialDisponivel: Dinheiro): Carteira {
            return when (usuario.tipo) {
                TipoUsuario.COMUM -> CarteiraComum(usuario.id, saldoInicialDisponivel)
                TipoUsuario.LOJISTA -> CarteiraLojista(usuario.id, saldoInicialDisponivel)
            }
        }

        /** Reconstitui uma carteira persistida (usado pelos adaptadores de persistência). */
        fun reconstituir(
            carteiraId: CarteiraId,
            usuarioId: UsuarioId,
            tipoConta: TipoConta,
            saldoDisponivel: Dinheiro,
            saldoReservado: Dinheiro,
            ultimaAtualizacao: Instant
        ): Carteira = when (tipoConta) {
            TipoConta.COMUM ->
                CarteiraComum(carteiraId, usuarioId, saldoDisponivel, saldoReservado, ultimaAtualizacao)

            TipoConta.LOJISTA ->
                CarteiraLojista(carteiraId, usuarioId, saldoDisponivel, saldoReservado, ultimaAtualizacao)
        }
    }
}
