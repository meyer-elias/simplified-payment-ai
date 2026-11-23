package com.eliasmeyer.spai.core.application.shared

import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher
import com.eliasmeyer.spai.core.domain.shared.DomainEventHandler

class DefaultDomainEventDispatcher(
    private val appLogger: AppLogger,
    eventHandlers: List<DomainEventHandler<out DomainEvent>>
) : DomainEventDispatcher {


    private data class RegisteredHandler(
        val name: String,
        val invoke: (DomainEvent) -> Unit
    )

    companion object {
        private val EMPTY_HANDLER_LIST = mutableListOf<DomainEventHandler<out DomainEvent>?>()
    }

    private val handlersByEventType: Map<Class<out DomainEvent>, List<RegisteredHandler>> =
        buildHandlerMap(eventHandlers)


    init {
        appLogger.info(
            "DomainEventDispatcher inicializado com {} handlers para {} tipos de evento",
            getHandlerCount(),
            getEventTypeCount()
        )
    }

    override fun dispatch(domainEvents: List<DomainEvent>) {
        if (domainEvents.isEmpty()) {
            appLogger.debug("Nenhum evento para despachar")
            return
        }

        appLogger.debug("Despachando {} eventos", domainEvents.size)
        domainEvents.forEach(::dispatchSingleEvent)
    }

    fun getHandlerCount(): Int = handlersByEventType.values.sumOf { it.size }

    fun getEventTypeCount(): Int = handlersByEventType.size

    private fun dispatchSingleEvent(event: DomainEvent) {
        val eventHandlers = handlersByEventType[event.javaClass]

        if (eventHandlers.isNullOrEmpty()) {
            appLogger.warn(
                "Nenhum handler encontrado para o tipo de evento: {}",
                event.javaClass.simpleName
            )
            return
        }

        appLogger.debug(
            "Processando evento {} com {} handlers",
            event.javaClass.simpleName,
            eventHandlers.size
        )

        eventHandlers.forEach { registeredHandler ->
            try {
                registeredHandler.invoke(event)
            } catch (e: Exception) {
                appLogger.error(
                    "Error handling event {} with handler {}: {}",
                    e,
                    event.javaClass.simpleName,
                    registeredHandler.name,
                    e.message
                )
            }
        }
    }

    private fun buildHandlerMap(
        eventHandlers: List<DomainEventHandler<out DomainEvent>>
    ): Map<Class<out DomainEvent>, List<RegisteredHandler>> {
        val indexedHandlers =
            LinkedHashMap<Class<out DomainEvent>, MutableList<RegisteredHandler>>(eventHandlers.size)

        eventHandlers.forEach { handler ->
            indexedHandlers
                .getOrPut(handler.eventType()) { mutableListOf() }
                .add(handler.toRegisteredHandler())
        }

        return indexedHandlers.mapValues { (_, handlers) -> handlers.toList() }
    }

    @Suppress("UNCHECKED_CAST")
    private fun DomainEventHandler<out DomainEvent>.toRegisteredHandler(): RegisteredHandler {
        val typedHandler = this as DomainEventHandler<DomainEvent>
        return RegisteredHandler(
            name = this::class.java.simpleName,
            invoke = typedHandler::handle
        )
    }
}