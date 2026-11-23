package com.eliasmeyer.spai.core.domain.model.transferencia.exception

/** Lançada quando uma transição de estado não é permitida a partir do estado atual. */
class TransferInvalidStateException(message: String) : TransferException(message)
