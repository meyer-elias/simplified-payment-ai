package com.eliasmeyer.spai.core.domain.shared

import com.eliasmeyer.spai.core.domain.shared.identifier.Identifiable
import java.util.function.Supplier

abstract class AggregateRoot<I>(
    id: I,
    domainEvents: MutableList<DomainEvent> = ArrayList()
) :
    Entity<I>(id) where I : Identifiable<*> {

    private val internalDomainEvents = domainEvents.toMutableList()

    protected fun registerEvent(event: Supplier<DomainEvent>) =
        internalDomainEvents.add(event.get())

    fun domainEvents(): List<DomainEvent> =
        internalDomainEvents.toMutableList()

    fun clearEvents() = internalDomainEvents.clear()

    fun hasEvents(): Boolean = internalDomainEvents.isNotEmpty()

}