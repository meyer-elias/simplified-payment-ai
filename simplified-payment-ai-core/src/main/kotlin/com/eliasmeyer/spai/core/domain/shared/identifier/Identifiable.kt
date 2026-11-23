package com.eliasmeyer.spai.core.domain.shared.identifier

import java.io.Serializable

interface Identifiable<T> : Serializable,
    Comparable<Identifiable<T>> where T : Serializable, T : Comparable<T> {

    fun identifier(): T

    fun asString(): String = identifier().toString()

    override fun compareTo(other: Identifiable<T>): Int =
        identifier().compareTo(other.identifier())

}