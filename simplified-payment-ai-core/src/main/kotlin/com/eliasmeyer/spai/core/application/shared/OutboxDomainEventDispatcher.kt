package com.eliasmeyer.spai.core.application.shared

import com.eliasmeyer.spai.core.application.ports.out.EventStorePort
import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher

/**
 * Transactional outbox: grava os eventos na mesma transação da operação de negócio.
 * Um processo separado (relay) publica os eventos pendentes no broker.
 */
class OutboxDomainEventDispatcher(
    private val appLogger: AppLogger,
    private val eventStorePort: EventStorePort
) : DomainEventDispatcher {

    override fun dispatch(domainEvents: List<DomainEvent>) {
        if (domainEvents.isEmpty()) {
            appLogger.debug("Nenhum evento para gravar no outbox")
            return
        }

        eventStorePort.store(domainEvents)
        appLogger.debug(
            "{} evento(s) gravado(s) no outbox: {}",
            domainEvents.size,
            domainEvents.map { it.javaClass.simpleName }
        )
    }
}
