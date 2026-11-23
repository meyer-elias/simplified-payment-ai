package com.eliasmeyer.spai.app.adapter.persistence

import com.eliasmeyer.spai.core.application.ports.AppTransactionManager
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

/** Transação programática: o limite transacional fica visível no caso de uso, sem `@Transactional`. */
@Component
class SpringTransactionManagerAdapter(transactionManager: PlatformTransactionManager) : AppTransactionManager {

    private val template = TransactionTemplate(transactionManager)

    @Suppress("UNCHECKED_CAST")
    override fun <T> execute(action: () -> T): T = template.execute { action() } as T
}
