package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.application.shared.ApplicationException

class MensagemNotificacaoException(message: String, cause: Throwable? = null) :
    ApplicationException(message, cause)