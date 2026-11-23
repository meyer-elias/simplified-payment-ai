package com.eliasmeyer.spai.core.domain.model.transferencia

import com.eliasmeyer.spai.core.domain.shared.identifier.Id
import java.util.*

class TransferenciaId : Id {

    constructor() : super()

    constructor(uuid: UUID) : super(uuid)

    constructor(uuid: String) : super(uuid)
}
