package com.eliasmeyer.spai.core.application.service

import com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
import com.eliasmeyer.spai.core.application.exception.CarteiraNaoEncontradaException
import com.eliasmeyer.spai.core.application.exception.TransferenciaNaoAutorizadaException
import com.eliasmeyer.spai.core.application.ports.AppTransactionManager
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirCommand
import com.eliasmeyer.spai.core.application.shared.logging.AppLogger
import com.eliasmeyer.spai.core.domain.model.carteira.Carteira
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.comum
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.lojista
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.reais
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.carteira.SaldoInsuficienteException
import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaId
import com.eliasmeyer.spai.core.domain.model.transferencia.TransferenciaStatus
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaCanceladaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaFalhadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaRealizadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaReservadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferUnavailableException
import com.eliasmeyer.spai.core.domain.ports.out.carteira.CarteiraOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaAutorizadorOutputPort
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaOutputPort
import com.eliasmeyer.spai.core.domain.shared.DomainEvent
import com.eliasmeyer.spai.core.domain.shared.DomainEventDispatcher
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TransferirServiceTest {

    // ---------- fakes em memória ----------

    private class FakeCarteiras(vararg carteiras: Pair<Long, Carteira>) : CarteiraOutputPort {
        val porCodigo = mutableMapOf(*carteiras)
        val salvas = mutableListOf<Carteira>()
        override fun findByUsuarioCodigo(codigo: Long) = porCodigo[codigo]
        override fun findByUsuarioCodigoForUpdate(codigo: Long) = porCodigo[codigo]
        override fun save(carteira: Carteira) {
            salvas += carteira
        }
    }

    private class FakeTransferencias : TransferenciaOutputPort {
        val porId = mutableMapOf<TransferenciaId, Transferencia>()
        val historicoStatus = mutableListOf<TransferenciaStatus>()
        override fun save(transferencia: Transferencia) {
            porId[transferencia.id] = transferencia
            historicoStatus += transferencia.status
        }

        override fun findByIdForUpdate(id: TransferenciaId) = porId[id]
    }

    private class FakeAutorizador(private val resposta: () -> Boolean) : TransferenciaAutorizadorOutputPort {
        var chamadas = 0
        override fun isAuthorized(transferencia: Transferencia): Boolean {
            chamadas++
            assertEquals(TransferenciaStatus.BLOCKED, transferencia.status, "autorizador deve ver a reserva feita")
            return resposta()
        }
    }

    private class FakeTx : AppTransactionManager {
        var transacoes = 0
        override fun <T> execute(action: () -> T): T {
            transacoes++
            return action()
        }
    }

    private class FakeDispatcher : DomainEventDispatcher {
        val eventos = mutableListOf<DomainEvent>()
        override fun dispatch(domainEvents: List<DomainEvent>) {
            eventos += domainEvents
        }
    }

    private object NoopLogger : AppLogger {
        override fun debug(message: String?, vararg args: Any?) = Unit
        override fun info(message: String?, vararg args: Any?) = Unit
        override fun warn(message: String?, vararg args: Any?) = Unit
        override fun error(message: String?, throwable: Throwable?, vararg args: Any?) = Unit
    }

    // ---------- cenário ----------

    private val pagador = comum("100.00")
    private val recebedor = lojista("0.00")
    private val carteiras = FakeCarteiras(PAGADOR to pagador, RECEBEDOR to recebedor)
    private val transferencias = FakeTransferencias()
    private val tx = FakeTx()
    private val dispatcher = FakeDispatcher()

    private fun service(autorizador: TransferenciaAutorizadorOutputPort) =
        TransferirService(carteiras, transferencias, autorizador, tx, dispatcher, NoopLogger)

    private fun comando(valor: String = "40.00", pagador: Long = PAGADOR, recebedor: Long = RECEBEDOR) =
        TransferirCommand(BigDecimal(valor), pagador, recebedor)

    private companion object {
        const val PAGADOR = 4L
        const val RECEBEDOR = 15L
    }

    @Test
    @DisplayName("Autorizada: debita o pagador, credita o recebedor e retorna DONE")
    fun shouldTransferWhenAuthorized() {
        val resultado = service(FakeAutorizador { true }).transferir(comando())

        assertEquals(TransferenciaStatus.DONE, resultado.status)
        assertEquals(reais("40.00").value, resultado.valor)
        assertEquals(PAGADOR, resultado.pagador)
        assertEquals(RECEBEDOR, resultado.recebedor)

        assertEquals(reais("60.00"), pagador.saldoDisponivel)
        assertEquals(Dinheiro.zero(), pagador.saldoReservado)
        assertEquals(reais("40.00"), recebedor.saldoDisponivel)

        assertEquals(2, tx.transacoes, "reserva e finalização em transações separadas")
        assertEquals(listOf(TransferenciaStatus.BLOCKED, TransferenciaStatus.DONE), transferencias.historicoStatus)
        assertIs<TransferenciaReservadaEvento>(dispatcher.eventos[0])
        assertIs<TransferenciaRealizadaEvento>(dispatcher.eventos[1])
        assertEquals(2, dispatcher.eventos.size)
    }

    @Test
    @DisplayName("Negada: cancela, devolve o valor ao pagador e lança TransferenciaNaoAutorizadaException")
    fun shouldRefundWhenDenied() {
        assertFailsWith<TransferenciaNaoAutorizadaException> {
            service(FakeAutorizador { false }).transferir(comando())
        }

        assertEquals(reais("100.00"), pagador.saldoDisponivel)
        assertEquals(Dinheiro.zero(), pagador.saldoReservado)
        assertEquals(Dinheiro.zero(), recebedor.saldoDisponivel)
        assertEquals(TransferenciaStatus.CANCEL, transferencias.historicoStatus.last())
        assertIs<TransferenciaCanceladaEvento>(dispatcher.eventos.last())
    }

    @Test
    @DisplayName("Autorizador indisponível: falha, devolve o valor e propaga AutorizadorIndisponivelException")
    fun shouldRefundWhenAuthorizerIsDown() {
        val causa = AutorizadorIndisponivelException("timeout")

        val ex = assertFailsWith<AutorizadorIndisponivelException> {
            service(FakeAutorizador { throw causa }).transferir(comando())
        }

        assertTrue(ex === causa)
        assertEquals(reais("100.00"), pagador.saldoDisponivel)
        assertEquals(Dinheiro.zero(), pagador.saldoReservado)
        assertEquals(TransferenciaStatus.FAIL, transferencias.historicoStatus.last())
        assertIs<TransferenciaFalhadaEvento>(dispatcher.eventos.last())
    }

    @Test
    @DisplayName("Erro inesperado no autorizador também estorna e vira AutorizadorIndisponivelException")
    fun shouldWrapUnexpectedAuthorizerErrors() {
        val ex = assertFailsWith<AutorizadorIndisponivelException> {
            service(FakeAutorizador { throw IllegalStateException("boom") }).transferir(comando())
        }

        assertIs<IllegalStateException>(ex.cause)
        assertEquals(reais("100.00"), pagador.saldoDisponivel)
    }

    @Test
    @DisplayName("Pagador ou recebedor inexistente: não chama o autorizador nem grava nada")
    fun shouldRejectUnknownUsers() {
        val autorizador = FakeAutorizador { true }

        assertFailsWith<CarteiraNaoEncontradaException> { service(autorizador).transferir(comando(pagador = 999)) }
        assertFailsWith<CarteiraNaoEncontradaException> { service(autorizador).transferir(comando(recebedor = 999)) }

        assertEquals(0, autorizador.chamadas)
        assertTrue(transferencias.porId.isEmpty())
        assertTrue(dispatcher.eventos.isEmpty())
    }

    @Test
    @DisplayName("Regra de negócio violada na reserva: não chama o autorizador")
    fun shouldNotCallAuthorizerOnBusinessRuleViolation() {
        val autorizador = FakeAutorizador { true }

        assertFailsWith<SaldoInsuficienteException> { service(autorizador).transferir(comando(valor = "100.01")) }
        assertFailsWith<TransferUnavailableException> {
            service(autorizador).transferir(comando(pagador = RECEBEDOR, recebedor = PAGADOR))
        }

        assertEquals(0, autorizador.chamadas)
        assertEquals(reais("100.00"), pagador.saldoDisponivel)
    }
}
