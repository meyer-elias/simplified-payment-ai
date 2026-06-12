package com.eliasmeyer.spai.core.domain.model.usuario

abstract class Documento(val rawNumero: String) {

    abstract fun getNumero(): String

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Documento) return false

        if (rawNumero != other.rawNumero) return false

        return true
    }

    override fun hashCode(): Int {
        return rawNumero.hashCode()
    }

    override fun toString(): String {
        return String.format("%s[%s]", this.javaClass.getSimpleName(), rawNumero)
    }
}