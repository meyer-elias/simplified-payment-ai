package com.eliasmeyer.spai.core.domain.model.usuario

data class Nome(val nome: String) {

    init {
        require(nome.length in 3..200, { "Nome deve ter entre 3 e 200 caracteres" })
    }
}
