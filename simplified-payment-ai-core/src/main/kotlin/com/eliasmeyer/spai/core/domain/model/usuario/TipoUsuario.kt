package com.eliasmeyer.spai.core.domain.model.usuario

enum class TipoUsuario {

    COMUM(1, "Comum"),
    LOJISTA(2, "Lojista");

    private val id: Int
    private val descricao: String

    constructor(id: Int, descricao: String) {
        this.id = id
        this.descricao = descricao
    }

}