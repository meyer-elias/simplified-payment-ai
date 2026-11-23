package com.eliasmeyer.spai.core.domain.ports.out.transferencia

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId

interface TransferenciaAutorizadorOutputPort {

    fun isAuthorized(id: UsuarioId): Boolean
}