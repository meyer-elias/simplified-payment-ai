package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.TipoUsuario
import com.eliasmeyer.spai.core.domain.model.usuario.Usuario

class CarteiraFactory private constructor() {

    companion object {
        fun create(usuario: Usuario, saldoInicialDisponivel: Dinheiro): Carteira {
            return when (usuario.tipo) {
                TipoUsuario.COMUM -> CarteiraComum(usuario.id, saldoInicialDisponivel)
                TipoUsuario.LOJISTA -> CarteiraLojista(usuario.id, saldoInicialDisponivel)
            }
        }
    }
}