package com.eliasmeyer.spai.core.domain.shared.identifier

import java.io.Serializable

abstract class GenericIdentifiable<T>(protected val id: T) :
    Identifiable<T>,
    Serializable where T : Serializable, T : Comparable<T> {

    override fun identifier(): T = id

    /**
     * Identificadores são value objects: dois ids do mesmo tipo e com o mesmo valor são iguais.
     * Sem isso, [com.eliasmeyer.spai.core.domain.shared.Entity.equals] compararia por referência.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || other.javaClass != this.javaClass) return false
        return id == (other as GenericIdentifiable<*>).id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "${javaClass.simpleName}($id)"
}
