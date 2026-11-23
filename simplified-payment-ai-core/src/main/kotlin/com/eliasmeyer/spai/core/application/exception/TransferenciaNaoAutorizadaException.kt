package com.eliasmeyer.spai.core.application.exception

import com.eliasmeyer.spai.core.application.shared.ApplicationException

class TransferenciaNaoAutorizadaException(message: String, cause: Throwable? = null) :
    ApplicationException(message, cause)