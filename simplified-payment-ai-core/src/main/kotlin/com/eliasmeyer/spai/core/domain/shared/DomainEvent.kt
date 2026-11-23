package com.eliasmeyer.spai.core.domain.shared

import java.time.Instant
import java.util.*

interface DomainEvent {

    fun eventId(): UUID

    fun aggregateType(): String

    fun aggregateId(): UUID

    fun occurredOn(): Instant

}
