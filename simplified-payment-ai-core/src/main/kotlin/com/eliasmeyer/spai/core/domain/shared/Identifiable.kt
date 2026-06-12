package com.eliasmeyer.spai.core.domain.shared

import java.io.Serializable

interface Identifiable<T> : Serializable,
    Comparable<Identifiable<T>> where T : Serializable, T : Comparable<T> {

    fun indentifier(): T

    fun asString(): String = indentifier().toString()

    override fun compareTo(other: Identifiable<T>): Int =
        indentifier().compareTo(other.indentifier())

}