package com.eliasmeyer.spai.core.domain.shared

import java.util.*
import kotlin.time.Instant

interface DomainEvent {

    fun eventId(): UUID

    fun aggregateType(): String

    fun aggregateId(): UUID

    fun occurredOn(): Instant

}