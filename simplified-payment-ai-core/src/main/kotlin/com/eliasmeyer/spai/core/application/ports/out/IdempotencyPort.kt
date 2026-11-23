package com.eliasmeyer.spai.core.application.ports.out

interface IdempotencyPort {

    fun isProcessed(key: String): Boolean

    fun register(key: String)

}