package com.eliasmeyer.spai.core.application.shared

import com.eliasmeyer.spai.core.application.ports.out.EventStorePort
import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher

class OutboxDomainEventDispatcher(
    private val appLogger: AppLogger,
    private val eventStorePort: EventStorePort
) :
    DomainEventDispatcher {


    override fun dispatch(domainEvents: List<DomainEvent>) {
        if (domainEvents.isEmpty()) {
            appLogger.info("No events found for $domainEvents")
            return
        }

        appLogger.info("Processing events $domainEvents")
        eventStorePort.store(domainEvents)
        appLogger.info("{}Processing events $domainEvents")
    }
}