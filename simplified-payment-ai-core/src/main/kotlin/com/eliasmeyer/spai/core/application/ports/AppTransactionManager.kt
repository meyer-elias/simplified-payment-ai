package com.eliasmeyer.spai.core.application.ports

/** Abstração de transação para a camada de aplicação não depender de framework. */
interface AppTransactionManager {

    /** Executa [action] em uma transação; qualquer exceção provoca rollback. */
    fun <T> execute(action: () -> T): T
}
