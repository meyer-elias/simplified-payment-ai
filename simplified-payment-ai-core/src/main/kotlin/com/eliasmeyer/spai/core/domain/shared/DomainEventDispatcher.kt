package com.eliasmeyer.spai.core.domain.shared

interface DomainEventDispatcher {

    fun dispatch(domainEvents: List<DomainEvent>)
}