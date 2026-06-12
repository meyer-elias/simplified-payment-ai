package com.eliasmeyer.spai.core.domain.model.usuario

import com.eliasmeyer.spai.core.domain.shared.Entity

abstract class Usuario private constructor(
    id: UsuarioId,
    val documento: Documento,
    val nome: Nome,
    val email: Email,
    val senha: String? = null,
    val tipo: TipoUsuario
) : Entity<UsuarioId>(id) {
    protected constructor(
        documento: Documento,
        nome: Nome,
        email: Email,
        senha: String,
        tipo: TipoUsuario
    ) : this(
        UsuarioId(),
        documento,
        nome,
        email,
        senha,
        tipo
    )

    protected constructor(
        id: UsuarioId,
        documento: Documento,
        nome: Nome,
        email: Email,
        tipo: TipoUsuario
    ) : this(id, documento, nome, email, null, tipo)

    fun isComum(): Boolean =
        tipo == TipoUsuario.COMUM

    fun isLojista(): Boolean =
        tipo == TipoUsuario.LOJISTA

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Usuario) return false
        if (!super.equals(other)) return false

        if (documento != other.documento) return false

        return true
    }

    override fun hashCode(): Int {
        var result = super.hashCode()
        result = 31 * result + documento.hashCode()
        return result
    }

    override fun toString(): String {
        return "Usuario(documento=$documento, nome=$nome, email=$email, tipo=$tipo)"
    }
}