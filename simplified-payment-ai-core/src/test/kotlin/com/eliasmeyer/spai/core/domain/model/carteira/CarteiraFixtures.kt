package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId

/** Atalhos para criar carteiras nos testes (os construtores são `internal`). */
object CarteiraFixtures {

    fun reais(valor: String): Dinheiro = Dinheiro.fromString(valor)

    fun comum(saldo: String = "100.00"): Carteira = CarteiraComum(UsuarioId(), reais(saldo))

    fun lojista(saldo: String = "0.00"): Carteira = CarteiraLojista(UsuarioId(), reais(saldo))
}
