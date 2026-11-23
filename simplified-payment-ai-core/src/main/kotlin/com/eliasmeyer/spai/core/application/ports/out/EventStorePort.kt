package com.eliasmeyer.spai.core.application.ports.out

import com.eliasmeyer.spai.core.domain.shared.DomainEvent

interface EventStorePort {

    fun store(events: List<DomainEvent>)
}