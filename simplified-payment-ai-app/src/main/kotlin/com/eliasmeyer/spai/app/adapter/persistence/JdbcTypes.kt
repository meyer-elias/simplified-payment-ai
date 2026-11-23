package com.eliasmeyer.spai.app.adapter.persistence

import java.sql.ResultSet
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.*

/** O driver do PostgreSQL mapeia `timestamptz` para [OffsetDateTime], não para [Instant]. */
internal fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)

internal fun ResultSet.getInstant(column: String): Instant =
    getObject(column, OffsetDateTime::class.java).toInstant()

internal fun ResultSet.getUuid(column: String): UUID = getObject(column, UUID::class.java)
