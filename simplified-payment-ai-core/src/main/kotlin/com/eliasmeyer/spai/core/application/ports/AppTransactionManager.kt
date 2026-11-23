package com.eliasmeyer.spai.core.application.ports

interface AppTransactionManager {

    fun execute(action: Runnable)
}