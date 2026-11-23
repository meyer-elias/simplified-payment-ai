package com.eliasmeyer.spai.core.domain.shared.identifier

import java.util.*

open class Id : GenericIdentifiable<UUID> {

    constructor(uuid: UUID) : super(uuid)

    constructor() : super(UUID.randomUUID())

    protected constructor(uuidString: String) : super(UUID.fromString(uuidString))
}
