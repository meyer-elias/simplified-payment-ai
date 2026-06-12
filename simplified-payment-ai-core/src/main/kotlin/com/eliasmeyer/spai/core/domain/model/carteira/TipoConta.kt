package com.eliasmeyer.spai.core.domain.model.carteira

enum class TipoConta(private val id: Int) {

    COMUM(1),
    LOJISTA(2);

    fun getValue(): Int = id
}