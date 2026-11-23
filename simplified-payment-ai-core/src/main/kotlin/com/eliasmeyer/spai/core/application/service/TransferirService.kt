package com.eliasmeyer.spai.core.application.service

import com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
import com.eliasmeyer.spai.core.application.exception.CarteiraNaoEncontradaException
import com.eliasmeyer.spai.core.application.exception.TransferenciaNaoAutorizadaException
import com.eliasmeyer.spai.core.application.ports.AppTransactionManager
import com.eliasmeyer.spai.core.application.ports.`in`.TransferenciaResultado
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirCommand
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirUseCase
import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaId
import com.eliasmeyer.spai.core.domain.ports.out.carteira.CarteiraOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaAutorizadorOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaOutputPort
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher

/**
 * Orquestra a transferência em duas transações curtas, sem segurar lock de banco
 * durante a chamada HTTP ao autorizador:
 *
 * 1. **Reserva** (tx 1): bloqueia a carteira do pagador, valida as regras e reserva o valor.
 * 2. **Autorização**: consulta o serviço externo, fora de transação.
 * 3. **Finalização** (tx 2): conclui (`done`), cancela (`cancel`, negada) ou falha
 *    (`fail`, autorizador indisponível). Nos dois últimos casos o valor volta ao pagador.
 *
 * Os eventos de domínio são gravados no outbox dentro de cada transação.
 */
class TransferirService(
    private val carteiras: CarteiraOutputPort,
    private val transferencias: TransferenciaOutputPort,
    private val autorizador: TransferenciaAutorizadorOutputPort,
    private val transactionManager: AppTransactionManager,
    private val eventDispatcher: DomainEventDispatcher,
    private val logger: AppLogger
) : TransferirUseCase {

    override fun transferir(command: TransferirCommand): TransferenciaResultado {
        val reservada = transactionManager.execute { reservar(command) }
        val id = reservada.id
        logger.info("Transferência {} reservada; consultando autorizador", id.asString())

        val autorizada = try {
            autorizador.isAuthorized(reservada)
        } catch (e: RuntimeException) {
            logger.error("Autorizador indisponível para a transferência {}", e, id.asString())
            finalizarComSeguranca(id) { it.fail() }
            throw e as? AutorizadorIndisponivelException
                ?: AutorizadorIndisponivelException("Serviço autorizador indisponível", e)
        }

        if (!autorizada) {
            logger.info("Transferência {} negada pelo autorizador", id.asString())
            finalizarComSeguranca(id) { it.cancel() }
            throw TransferenciaNaoAutorizadaException("Transferência ${id.asString()} não autorizada")
        }

        val concluida = finalizar(id) { it.done() }
        logger.info("Transferência {} concluída", id.asString())
        return concluida.toResultado(command)
    }

    private fun reservar(command: TransferirCommand): Transferencia {
        val pagador = carteiras.findByUsuarioCodigoForUpdate(command.pagador)
            ?: throw CarteiraNaoEncontradaException("Pagador ${command.pagador} não encontrado")
        val recebedor = carteiras.findByUsuarioCodigo(command.recebedor)
            ?: throw CarteiraNaoEncontradaException("Recebedor ${command.recebedor} não encontrado")

        val transferencia = Transferencia.criar(pagador, recebedor, Dinheiro(command.valor))
        transferencia.reserve()

        carteiras.save(pagador)
        transferencias.save(transferencia)
        publicarEventos(transferencia)
        return transferencia
    }

    private fun finalizar(id: TransferenciaId, acao: (Transferencia) -> Unit): Transferencia =
        transactionManager.execute {
            val transferencia = transferencias.findByIdForUpdate(id)
                ?: throw IllegalStateException("Transferência ${id.asString()} não encontrada para finalizar")

            acao(transferencia)

            carteiras.save(transferencia.payerWallet)
            carteiras.save(transferencia.receiverWallet)
            transferencias.save(transferencia)
            publicarEventos(transferencia)
            transferencia
        }

    /**
     * Usado nos caminhos de erro: se o estorno falhar (ex.: banco fora), a transferência
     * permanece BLOCKED e deve ser resolvida por um job de reconciliação. A exceção original
     * de negócio continua sendo a que chega ao cliente.
     */
    private fun finalizarComSeguranca(id: TransferenciaId, acao: (Transferencia) -> Unit) {
        try {
            finalizar(id, acao)
        } catch (e: RuntimeException) {
            logger.error("Falha ao estornar a transferência {}; ficará BLOCKED para reconciliação", e, id.asString())
        }
    }

    private fun publicarEventos(transferencia: Transferencia) {
        eventDispatcher.dispatch(transferencia.domainEvents())
        transferencia.clearEvents()
    }

    private fun Transferencia.toResultado(command: TransferirCommand) = TransferenciaResultado(
        id = id.identifier(),
        status = status,
        valor = amount.value,
        pagador = command.pagador,
        recebedor = command.recebedor,
        atualizadaEm = instantAt
    )
}
