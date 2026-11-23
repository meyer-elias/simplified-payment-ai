package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.application.shared.ApplicationException

class TransferenciaNaoEncontradaException(message: String, cause: Throwable? = null) :
    ApplicationException(message, cause)
