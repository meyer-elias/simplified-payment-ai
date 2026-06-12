package com.eliasmeyer.spai.core.domain.model.usuario

class UsuarioComum(
    cpf: Cpf,
    nome: Nome,
    email: Email,
    senha: String
) : Usuario(
    cpf,
    nome,
    email,
    senha,
    TipoUsuario.COMUM
) {

    constructor(
        cpf: Cpf,
        nome: Nome,
        email: Email
    ) : this(cpf, nome, email, "")
}