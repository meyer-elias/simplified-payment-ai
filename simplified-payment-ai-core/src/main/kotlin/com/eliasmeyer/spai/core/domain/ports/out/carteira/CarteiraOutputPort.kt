package com.eliasmeyer.spai.core.domain.ports.out.carteira

import com.eliasmeyer.spai.core.domain.model.carteira.Carteira
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import java.util.*

interface CarteiraOutputPort {

    fun findBy(carteiraId: CarteiraId): Optional<Carteira>

    fun save(carteira: Carteira)
}