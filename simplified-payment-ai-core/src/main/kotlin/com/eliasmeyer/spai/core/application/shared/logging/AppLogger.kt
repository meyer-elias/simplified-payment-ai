package com.eliasmeyer.spai.core.application.shared.logging

interface AppLogger {

    fun debug(message: String?, vararg args: Any?)

    fun info(message: String?, vararg args: Any?)

    fun warn(message: String?, vararg args: Any?)

    fun error(message: String?, throwable: Throwable?, vararg args: Any?)
}