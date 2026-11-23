package com.eliasmeyer.spai.app.adapter.logging

import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import org.slf4j.Logger
import org.slf4j.LoggerFactory

class Slf4jAppLogger(type: Class<*>) : AppLogger {

    private val logger: Logger = LoggerFactory.getLogger(type)

    override fun debug(message: String?, vararg args: Any?) = logger.debug(message, *args)

    override fun info(message: String?, vararg args: Any?) = logger.info(message, *args)

    override fun warn(message: String?, vararg args: Any?) = logger.warn(message, *args)

    override fun error(message: String?, throwable: Throwable?, vararg args: Any?) =
        logger.error(message, *args, throwable)
}
