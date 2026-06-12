package com.eliasmeyer.spai.core.domain.model.usuario

class Lojista(
    cnpj: Cnpj,
    nome: Nome,
    email: Email,
    senha: String
) : Usuario(
    cnpj,
    nome,
    email,
    senha,
    TipoUsuario.LOJISTA
) {

    constructor(
        cnpj: Cnpj,
        nome: Nome,
        email: Email
    ) : this(cnpj, nome, email, "")
}