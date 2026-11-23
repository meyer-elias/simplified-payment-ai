package com.eliasmeyer.spai.app.adapter.persistence

import com.eliasmeyer.spai.core.application.ports.out.EventStorePort
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper

/** Grava os eventos na tabela `outbox_eventos`, na transação corrente. */
@Repository
class JdbcOutboxEventStore(
    private val jdbc: JdbcClient,
    private val jsonMapper: JsonMapper
) : EventStorePort {

    override fun store(events: List<DomainEvent>) {
        events.forEach { event ->
            jdbc.sql(
                """
                INSERT INTO outbox_eventos (id, aggregate_type, aggregate_id, event_type, payload, ocorrido_em)
                VALUES (:id, :aggregateType, :aggregateId, :eventType, CAST(:payload AS jsonb), :ocorridoEm)
                """
            )
                .param("id", event.eventId())
                .param("aggregateType", event.aggregateType())
                .param("aggregateId", event.aggregateId())
                .param("eventType", event.javaClass.simpleName)
                .param("payload", jsonMapper.writeValueAsString(event))
                .param("ocorridoEm", event.occurredOn().toDb())
                .update()
        }
    }
}
