package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.application.shared.ApplicationException

class TransferenciaIndisponivelException(message: String, cause: Throwable? = null) :
    ApplicationException(message, cause)