package com.eliasmeyer.spai.core.application.shared

open class ApplicationException(message: String, cause: Throwable? = null) :
    RuntimeException(message, cause)