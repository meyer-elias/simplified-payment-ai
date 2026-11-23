package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.application.shared.ApplicationException

class RegistradorUsuarioIndisponivelException(message: String, cause: Throwable? = null) :
    ApplicationException(message, cause)