package com.eliasmeyer.spai.core.domain.shared

interface DomainEventHandler<T : DomainEvent> {

    fun handle(domainEvent: T)

    fun eventType(): Class<T>
}