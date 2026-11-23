package com.eliasmeyer.spai.core.domain.ports.out.transferencia

import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia

interface TransferenciaAutorizadorOutputPort {

    /**
     * Consulta o serviço autorizador externo.
     *
     * @return `true` se autorizada, `false` se negada.
     * @throws com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
     *         quando não for possível obter uma resposta (timeout, erro 5xx, resposta inválida).
     */
    fun isAuthorized(transferencia: Transferencia): Boolean
}
