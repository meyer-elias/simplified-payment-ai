package com.eliasmeyer.spai.core.domain.model.transferencia

import com.eliasmeyer.spai.core.domain.model.carteira.Carteira
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraComum
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.comum
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.lojista
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.reais
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.carteira.SaldoInsuficienteException
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaCanceladaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaFalhadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaRealizadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaReservadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferInvalidAmountException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferInvalidStateException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferToYourselfException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferUnavailableException
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TransferenciaTest {

    private fun transferencia(
        payer: Carteira = comum("100.00"),
        payee: Carteira = lojista("0.00"),
        valor: String = "40.00"
    ) = Transferencia.criar(payer, payee, reais(valor))

    private fun reservada(payer: Carteira = comum("100.00"), payee: Carteira = lojista("0.00")) =
        transferencia(payer, payee).also { it.reserve(); it.clearEvents() }

    @Test
    @DisplayName("Nova transferência deve iniciar como CREATED, sem eventos")
    fun shouldStartCreated() {
        val t = transferencia()

        assertEquals(TransferenciaStatus.CREATED, t.status)
        assertFalse(t.hasEvents())
    }

    @Nested
    @DisplayName("reserve()")
    inner class Reserve {

        @Test
        @DisplayName("Deve reservar o valor no pagador e ir para BLOCKED")
        fun shouldReserve() {
            val payer = comum("100.00")
            val payee = lojista("0.00")
            val t = transferencia(payer, payee)

            t.reserve()

            assertEquals(TransferenciaStatus.BLOCKED, t.status)
            assertEquals(reais("60.00"), payer.saldoDisponivel)
            assertEquals(reais("40.00"), payer.saldoReservado)
            assertEquals(Dinheiro.zero(), payee.saldoDisponivel)
            assertIs<TransferenciaReservadaEvento>(t.domainEvents().single())
        }

        @Test
        @DisplayName("Não deve transferir para a mesma carteira, mesmo com instâncias diferentes")
        fun shouldRejectTransferToYourself() {
            val payer = comum("100.00")
            val mesmaCarteira = CarteiraComum(
                payer.carteiraId, payer.usuarioId, payer.saldoDisponivel, payer.saldoReservado, Instant.now()
            )
            val t = transferencia(payer, mesmaCarteira)

            val ex = assertFailsWith<TransferToYourselfException> { t.reserve() }

            assertTrue(ex.message!!.contains(t.id.asString()))
            assertEquals(TransferenciaStatus.CREATED, t.status)
            assertEquals(reais("100.00"), payer.saldoDisponivel)
        }

        @Test
        @DisplayName("Não deve permitir transferência de valor zero")
        fun shouldRejectZeroAmount() {
            val t = transferencia(valor = "0.00")

            assertFailsWith<TransferInvalidAmountException> { t.reserve() }
            assertEquals(TransferenciaStatus.CREATED, t.status)
        }

        @Test
        @DisplayName("Lojista não pode enviar dinheiro")
        fun shouldRejectMerchantPayer() {
            val payer = lojista("500.00")
            val t = transferencia(payer, comum("0.00"))

            assertFailsWith<TransferUnavailableException> { t.reserve() }
            assertEquals(reais("500.00"), payer.saldoDisponivel)
        }

        @Test
        @DisplayName("Usuário comum pode transferir para outro usuário comum")
        fun shouldAllowCommonToCommon() {
            val t = transferencia(comum("100.00"), comum("0.00"))

            t.reserve()

            assertEquals(TransferenciaStatus.BLOCKED, t.status)
        }

        @Test
        @DisplayName("Sem saldo: deve falhar, manter o saldo e registrar evento de falha")
        fun shouldFailOnInsufficientBalance() {
            val payer = comum("10.00")
            val t = transferencia(payer, valor = "10.01")

            assertFailsWith<SaldoInsuficienteException> { t.reserve() }

            assertEquals(TransferenciaStatus.FAIL, t.status)
            assertEquals(reais("10.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
            assertIs<TransferenciaFalhadaEvento>(t.domainEvents().single())
        }

        @Test
        @DisplayName("Não deve reservar duas vezes")
        fun shouldNotReserveTwice() {
            val payer = comum("100.00")
            val t = reservada(payer)

            assertFailsWith<TransferInvalidStateException> { t.reserve() }
            assertEquals(reais("60.00"), payer.saldoDisponivel)
            assertEquals(reais("40.00"), payer.saldoReservado)
        }
    }

    @Nested
    @DisplayName("done()")
    inner class Done {

        @Test
        @DisplayName("Deve debitar o pagador, creditar o recebedor e registrar o evento")
        fun shouldCompleteTransfer() {
            val payer = comum("100.00")
            val payee = lojista("5.00")
            val t = reservada(payer, payee)

            t.done()

            assertEquals(TransferenciaStatus.DONE, t.status)
            assertEquals(reais("60.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
            assertEquals(reais("45.00"), payee.saldoDisponivel)

            val evento = assertIs<TransferenciaRealizadaEvento>(t.domainEvents().single())
            assertEquals(t.id.identifier(), evento.aggregateId())
            assertEquals(payer.carteiraId.identifier(), evento.carteiraOrigemId)
            assertEquals(payee.carteiraId.identifier(), evento.carteiraDestinoId)
            assertEquals(reais("40.00").value, evento.valor)
            assertEquals("Transferencia", evento.aggregateType())
        }

        @Test
        @DisplayName("Não deve concluir antes de reservar")
        fun shouldNotCompleteBeforeReserve() {
            val payer = comum("100.00")
            val payee = lojista("0.00")
            val t = transferencia(payer, payee)

            assertFailsWith<TransferInvalidStateException> { t.done() }
            assertEquals(reais("100.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payee.saldoDisponivel)
        }

        @Test
        @DisplayName("Não deve concluir duas vezes (sem crédito em dobro)")
        fun shouldNotCompleteTwice() {
            val payee = lojista("0.00")
            val t = reservada(payee = payee)
            t.done()

            assertFailsWith<TransferInvalidStateException> { t.done() }
            assertEquals(reais("40.00"), payee.saldoDisponivel)
        }
    }

    @Nested
    @DisplayName("cancel() e fail()")
    inner class Estorno {

        @Test
        @DisplayName("Cancelar deve devolver o valor ao pagador")
        fun cancelShouldRefundPayer() {
            val payer = comum("100.00")
            val payee = lojista("0.00")
            val t = reservada(payer, payee)

            t.cancel()

            assertEquals(TransferenciaStatus.CANCEL, t.status)
            assertEquals(reais("100.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
            assertEquals(Dinheiro.zero(), payee.saldoDisponivel)
            assertIs<TransferenciaCanceladaEvento>(t.domainEvents().single())
        }

        @Test
        @DisplayName("Não deve cancelar antes de reservar")
        fun shouldNotCancelBeforeReserve() {
            assertFailsWith<TransferInvalidStateException> { transferencia().cancel() }
        }

        @Test
        @DisplayName("Não deve cancelar transferência concluída")
        fun shouldNotCancelDone() {
            val payer = comum("100.00")
            val t = reservada(payer)
            t.done()

            assertFailsWith<TransferInvalidStateException> { t.cancel() }
            assertEquals(reais("60.00"), payer.saldoDisponivel)
        }

        @Test
        @DisplayName("Falha após a reserva deve devolver o valor ao pagador")
        fun failAfterReserveShouldRefund() {
            val payer = comum("100.00")
            val t = reservada(payer)

            t.fail()

            assertEquals(TransferenciaStatus.FAIL, t.status)
            assertEquals(reais("100.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
            assertIs<TransferenciaFalhadaEvento>(t.domainEvents().single())
        }

        @Test
        @DisplayName("Falha antes da reserva não deve mexer nos saldos")
        fun failBeforeReserveShouldNotTouchBalance() {
            val payer = comum("100.00")
            val t = transferencia(payer)

            t.fail()

            assertEquals(TransferenciaStatus.FAIL, t.status)
            assertEquals(reais("100.00"), payer.saldoDisponivel)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
        }

        @Test
        @DisplayName("Não deve falhar transferência já cancelada")
        fun shouldNotFailCanceled() {
            val payer = comum("100.00")
            val t = reservada(payer)
            t.cancel()

            assertFailsWith<TransferInvalidStateException> { t.fail() }
            assertEquals(reais("100.00"), payer.saldoDisponivel)
        }
    }

    @Nested
    @DisplayName("reconstituir()")
    inner class Reconstituir {

        @ParameterizedTest
        @EnumSource(TransferenciaStatus::class)
        @DisplayName("Deve restaurar id e status sem registrar eventos")
        fun shouldRestore(status: TransferenciaStatus) {
            val id = TransferenciaId()
            val instante = Instant.parse("2026-01-01T10:00:00Z")

            val t = Transferencia.reconstituir(id, comum(), lojista(), reais("1.00"), status, instante)

            assertEquals(id, t.id)
            assertEquals(status, t.status)
            assertEquals(instante, t.instantAt)
            assertFalse(t.hasEvents())
        }

        @Test
        @DisplayName("Transferência reconstituída como BLOCKED pode ser concluída")
        fun restoredBlockedCanBeCompleted() {
            val payer = CarteiraComum(
                CarteiraId(),
                UsuarioId(),
                reais("60.00"), reais("40.00"), Instant.now()
            )
            val payee = lojista("0.00")
            val t = Transferencia.reconstituir(
                TransferenciaId(), payer, payee, reais("40.00"), TransferenciaStatus.BLOCKED, Instant.now()
            )

            t.done()

            assertEquals(TransferenciaStatus.DONE, t.status)
            assertEquals(Dinheiro.zero(), payer.saldoReservado)
            assertEquals(reais("40.00"), payee.saldoDisponivel)
        }
    }

    @Test
    @DisplayName("Eventos devem expor data de ocorrência sem estourar a pilha")
    fun eventsShouldExposeOccurredOn() {
        val antes = Instant.now()
        val t = transferencia()
        t.reserve()

        val evento = t.domainEvents().single()

        assertFalse(evento.occurredOn().isBefore(antes))
        assertFalse(evento.occurredOn().isAfter(Instant.now()))
    }

    @ParameterizedTest
    @EnumSource(TransferenciaStatus::class)
    @DisplayName("TransferenciaState.of deve mapear cada status para o seu estado")
    fun stateShouldMapEveryStatus(status: TransferenciaStatus) {
        assertEquals(status, TransferenciaState.of(status).status)
    }
}
