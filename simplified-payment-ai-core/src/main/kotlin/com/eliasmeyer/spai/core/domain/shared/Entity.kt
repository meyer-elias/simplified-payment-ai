package com.eliasmeyer.spai.core.domain.shared

import com.eliasmeyer.spai.core.domain.shared.identifier.Identifiable
import java.io.Serializable

abstract class Entity<I>(val id: I) where I : Identifiable<*> {

    @Suppress("UNCHECKED_CAST")
    fun <R> getIdValue(): R where R : Serializable, R : Comparable<R> {
        return id.identifier() as R
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Entity<*>) return false

        if (id != other.id) return false

        return true
    }

    override fun hashCode(): Int {
        return id.hashCode()
    }

    override fun toString(): String {
        return "Entity(id=$id)"
    }
}