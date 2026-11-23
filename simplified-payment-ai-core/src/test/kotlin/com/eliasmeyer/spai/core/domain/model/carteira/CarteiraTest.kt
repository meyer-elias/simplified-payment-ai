package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.comum
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.lojista
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFixtures.reais
import com.eliasmeyer.spai.core.domain.model.usuario.Cnpj
import com.eliasmeyer.spai.core.domain.model.usuario.Cpf
import com.eliasmeyer.spai.core.domain.model.usuario.Email
import com.eliasmeyer.spai.core.domain.model.usuario.Lojista
import com.eliasmeyer.spai.core.domain.model.usuario.Nome
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioComum
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CarteiraTest {

    @Nested
    @DisplayName("Reserva de saldo")
    inner class Reservar {

        @Test
        @DisplayName("Deve mover o valor do saldo disponível para o reservado")
        fun shouldMoveToReserved() {
            val carteira = comum("100.00")

            carteira.reservar(reais("30.00"))

            assertEquals(reais("70.00"), carteira.saldoDisponivel)
            assertEquals(reais("30.00"), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Deve permitir reservar exatamente o saldo disponível")
        fun shouldReserveWholeBalance() {
            val carteira = comum("50.00")

            carteira.reservar(reais("50.00"))

            assertEquals(Dinheiro.zero(), carteira.saldoDisponivel)
            assertEquals(reais("50.00"), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Deve lançar SaldoInsuficienteException sem alterar os saldos")
        fun shouldRejectInsufficientBalance() {
            val carteira = comum("10.00")

            assertFailsWith<SaldoInsuficienteException> { carteira.reservar(reais("10.01")) }

            assertEquals(reais("10.00"), carteira.saldoDisponivel)
            assertEquals(Dinheiro.zero(), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Deve atualizar a data da última atualização")
        fun shouldTouchLastUpdate() {
            val antes = Instant.now()
            val carteira = comum("10.00")

            carteira.reservar(reais("1.00"))

            assertFalse(carteira.ultimaAtualizacao.isBefore(antes))
        }
    }

    @Nested
    @DisplayName("Confirmação e cancelamento de reserva")
    inner class ConfirmarCancelar {

        @Test
        @DisplayName("Confirmar deve consumir o valor reservado")
        fun shouldConfirmReservation() {
            val carteira = comum("100.00")
            carteira.reservar(reais("40.00"))

            carteira.confirmarReserva(reais("40.00"))

            assertEquals(reais("60.00"), carteira.saldoDisponivel)
            assertEquals(Dinheiro.zero(), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Cancelar deve devolver o valor reservado ao saldo disponível")
        fun shouldCancelReservation() {
            val carteira = comum("100.00")
            carteira.reservar(reais("40.00"))

            carteira.cancelarReserva(reais("40.00"))

            assertEquals(reais("100.00"), carteira.saldoDisponivel)
            assertEquals(Dinheiro.zero(), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Não deve confirmar valor maior que o reservado")
        fun shouldRejectConfirmWithoutReservation() {
            val carteira = comum("100.00")

            assertFailsWith<CarteiraException> { carteira.confirmarReserva(reais("1.00")) }
            assertEquals(reais("100.00"), carteira.saldoDisponivel)
        }

        @Test
        @DisplayName("Não deve cancelar valor maior que o reservado")
        fun shouldRejectCancelWithoutReservation() {
            val carteira = comum("100.00")
            carteira.reservar(reais("10.00"))

            assertFailsWith<CarteiraException> { carteira.cancelarReserva(reais("10.01")) }
            assertEquals(reais("90.00"), carteira.saldoDisponivel)
            assertEquals(reais("10.00"), carteira.saldoReservado)
        }
    }

    @Test
    @DisplayName("Creditar deve somar ao saldo disponível")
    fun shouldCredit() {
        val carteira = lojista("5.00")

        carteira.creditar(reais("2.50"))

        assertEquals(reais("7.50"), carteira.saldoDisponivel)
    }

    @Nested
    @DisplayName("Tipo de conta")
    inner class TipoDeConta {

        @Test
        @DisplayName("Carteira comum pode enviar dinheiro, mesmo sem saldo")
        fun commonWalletCanSend() {
            val carteira = comum("0.00")

            assertTrue(carteira.podeEnviarDinheiro())
            assertFalse(carteira.temSaldo())
        }

        @Test
        @DisplayName("Carteira de lojista não pode enviar dinheiro, mesmo com saldo")
        fun merchantWalletCannotSend() {
            val carteira = lojista("1000.00")

            assertFalse(carteira.podeEnviarDinheiro())
            assertTrue(carteira.temSaldo())
        }

        @Test
        @DisplayName("Carteira comum reconstituída deve manter o tipo COMUM")
        fun reconstitutedCommonWalletKeepsType() {
            val carteira = CarteiraComum(
                CarteiraId(), UsuarioId(), reais("10.00"), reais("2.00"), Instant.now()
            )

            assertEquals(TipoConta.COMUM, carteira.tipoConta)
            assertTrue(carteira.podeEnviarDinheiro())
            assertEquals(reais("2.00"), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Carteira de lojista reconstituída deve manter o tipo LOJISTA")
        fun reconstitutedMerchantWalletKeepsType() {
            val carteira = CarteiraLojista(
                CarteiraId(), UsuarioId(), reais("10.00"), Dinheiro.zero(), Instant.now()
            )

            assertEquals(TipoConta.LOJISTA, carteira.tipoConta)
            assertFalse(carteira.podeEnviarDinheiro())
        }
    }

    @Nested
    @DisplayName("Igualdade")
    inner class Igualdade {

        @Test
        @DisplayName("Instâncias diferentes com o mesmo id devem ser iguais")
        fun shouldBeEqualById() {
            val carteiraId = CarteiraId()
            val usuarioId = UsuarioId()
            val a = CarteiraComum(carteiraId, usuarioId, reais("10.00"), Dinheiro.zero(), Instant.now())
            val b = CarteiraComum(carteiraId, usuarioId, reais("99.00"), Dinheiro.zero(), Instant.now())

            assertEquals(a, b)
            assertEquals(a.hashCode(), b.hashCode())
        }

        @Test
        @DisplayName("Carteiras com ids diferentes não devem ser iguais")
        fun shouldNotBeEqualWithDifferentIds() {
            assertNotEquals(comum(), comum())
        }
    }

    @Nested
    @DisplayName("CarteiraFactory")
    inner class Factory {

        @Test
        @DisplayName("Usuário comum deve receber carteira comum")
        fun shouldCreateCommonWallet() {
            val usuario = UsuarioComum(Cpf("52998224725"), Nome("Maria Silva"), Email("maria@email.com"))

            val carteira = CarteiraFactory.create(usuario, reais("15.00"))

            assertIs<CarteiraComum>(carteira)
            assertEquals(usuario.id, carteira.usuarioId)
            assertEquals(reais("15.00"), carteira.saldoDisponivel)
            assertEquals(Dinheiro.zero(), carteira.saldoReservado)
        }

        @Test
        @DisplayName("Lojista deve receber carteira de lojista")
        fun shouldCreateMerchantWallet() {
            val lojista = Lojista(Cnpj("11222333000181"), Nome("Loja do Zé"), Email("loja@email.com"))

            val carteira = CarteiraFactory.create(lojista, Dinheiro.zero())

            assertIs<CarteiraLojista>(carteira)
            assertEquals(TipoConta.LOJISTA, carteira.tipoConta)
        }
    }
}
