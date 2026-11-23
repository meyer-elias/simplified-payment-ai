package com.eliasmeyer.spai.core.domain.model.transferencia

enum class TransferenciaStatus(val code: Short) {
    CREATED(1),
    BLOCKED(2),
    DONE(3),
    CANCEL(4),
    FAIL(5);
}