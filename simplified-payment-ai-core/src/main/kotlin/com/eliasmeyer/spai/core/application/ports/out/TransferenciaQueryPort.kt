package com.eliasmeyer.spai.core.application.ports.out

import com.eliasmeyer.spai.core.application.ports.`in`.TransferenciaResultado
import java.util.*

/** Lado de leitura (CQRS): consulta projeções sem reconstituir o agregado. */
interface TransferenciaQueryPort {

    fun buscar(id: UUID): TransferenciaResultado?
}
