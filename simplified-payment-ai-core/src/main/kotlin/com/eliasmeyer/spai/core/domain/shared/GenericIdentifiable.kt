package com.eliasmeyer.spai.core.domain.shared

import java.io.Serializable

abstract class GenericIdentifiable<T>(protected val id: T) :
    Identifiable<T>,
    Serializable where T : Serializable, T : Comparable<T> {

    override fun indentifier(): T = id
}