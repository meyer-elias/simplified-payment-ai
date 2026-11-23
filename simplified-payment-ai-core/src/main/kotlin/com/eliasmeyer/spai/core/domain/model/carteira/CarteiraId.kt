package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.shared.identifier.Id
import java.util.*

class CarteiraId(uuid: UUID) : Id(uuid) {

    constructor(uuidString: String) : this(UUID.fromString(uuidString))

    constructor() : this(UUID.randomUUID())
}