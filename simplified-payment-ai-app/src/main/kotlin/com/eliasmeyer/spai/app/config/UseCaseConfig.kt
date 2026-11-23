package com.eliasmeyer.spai.app.config

import com.eliasmeyer.spai.app.adapter.logging.Slf4jAppLogger
import com.eliasmeyer.spai.core.application.ports.AppTransactionManager
import com.eliasmeyer.spai.core.application.ports.`in`.ConsultarTransferenciaUseCase
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirUseCase
import com.eliasmeyer.spai.core.application.ports.out.EventStorePort
import com.eliasmeyer.spai.core.application.ports.out.TransferenciaQueryPort
import com.eliasmeyer.spai.core.application.service.ConsultarTransferenciaService
import com.eliasmeyer.spai.core.application.service.TransferirService
import com.eliasmeyer.spai.core.application.shared.OutboxDomainEventDispatcher
import com.eliasmeyer.spai.core.domain.ports.out.carteira.CarteiraOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaAutorizadorOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaOutputPort
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * O módulo core não conhece o Spring: os casos de uso são montados aqui, de forma explícita
 * (composition root), recebendo os adaptadores pelas portas.
 */
@Configuration(proxyBeanMethods = false)
class UseCaseConfig {

    @Bean
    fun domainEventDispatcher(eventStore: EventStorePort): DomainEventDispatcher =
        OutboxDomainEventDispatcher(Slf4jAppLogger(OutboxDomainEventDispatcher::class.java), eventStore)

    @Bean
    fun transferirUseCase(
        carteiras: CarteiraOutputPort,
        transferencias: TransferenciaOutputPort,
        autorizador: TransferenciaAutorizadorOutputPort,
        transactionManager: AppTransactionManager,
        eventDispatcher: DomainEventDispatcher
    ): TransferirUseCase = TransferirService(
        carteiras,
        transferencias,
        autorizador,
        transactionManager,
        eventDispatcher,
        Slf4jAppLogger(TransferirService::class.java)
    )

    @Bean
    fun consultarTransferenciaUseCase(query: TransferenciaQueryPort): ConsultarTransferenciaUseCase =
        ConsultarTransferenciaService(query)
}
