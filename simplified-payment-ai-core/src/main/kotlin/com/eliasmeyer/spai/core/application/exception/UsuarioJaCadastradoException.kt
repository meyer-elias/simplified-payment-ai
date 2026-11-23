package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.domain.shared.DomainException

class UsuarioJaCadastradoException(message: String, cause: Throwable? = null) :
    DomainException(message)