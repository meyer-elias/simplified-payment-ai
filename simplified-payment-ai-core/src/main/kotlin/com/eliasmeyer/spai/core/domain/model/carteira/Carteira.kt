package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import java.time.Instant

/**
 * Carteira do usuário. O saldo é dividido em:
 * - [saldoDisponivel]: pode ser usado em novas transferências;
 * - [saldoReservado]: bloqueado por transferências em andamento, aguardando confirmação ou estorno.
 */
abstract class Carteira(
    val carteiraId: CarteiraId,
    val usuarioId: UsuarioId,
    saldoDisponivel: Dinheiro,
    saldoReservado: Dinheiro,
    val tipoConta: TipoConta,
    ultimaAtualizacao: Instant = Instant.now()
) {
    var saldoDisponivel: Dinheiro = saldoDisponivel
        private set

    var saldoReservado: Dinheiro = saldoReservado
        private set

    var ultimaAtualizacao: Instant = ultimaAtualizacao
        private set

    internal constructor(
        usuarioId: UsuarioId,
        saldoDisponivel: Dinheiro,
        tipoConta: TipoConta
    ) : this(CarteiraId(), usuarioId, saldoDisponivel, Dinheiro.zero(), tipoConta)

    /** Regra de negócio: apenas contas comuns enviam dinheiro; lojistas só recebem. */
    fun podeEnviarDinheiro(): Boolean = tipoConta == TipoConta.COMUM

    fun temSaldo(): Boolean = saldoDisponivel.isGreaterThan(Dinheiro.zero())

    fun creditar(dinheiro: Dinheiro) {
        saldoDisponivel += dinheiro
        tocar()
    }

    /** Move [dinheiro] do saldo disponível para o reservado. */
    fun reservar(dinheiro: Dinheiro) {
        if (saldoDisponivel.isLessThan(dinheiro)) {
            throw SaldoInsuficienteException(
                String.format("Usuário [%s] sem saldo financeiro.", usuarioId)
            )
        }
        saldoDisponivel -= dinheiro
        saldoReservado += dinheiro
        tocar()
    }

    /** Efetiva a saída do dinheiro reservado (a transferência foi concluída). */
    internal fun confirmarReserva(dinheiro: Dinheiro) {
        garantirReserva(dinheiro)
        saldoReservado -= dinheiro
        tocar()
    }

    /** Devolve o dinheiro reservado para o saldo disponível (estorno). */
    internal fun cancelarReserva(dinheiro: Dinheiro) {
        garantirReserva(dinheiro)
        saldoReservado -= dinheiro
        saldoDisponivel += dinheiro
        tocar()
    }

    private fun garantirReserva(dinheiro: Dinheiro) {
        if (saldoReservado.isLessThan(dinheiro)) {
            throw CarteiraException(
                String.format(
                    "Carteira [%s] não possui reserva de %s (reservado: %s).",
                    carteiraId, dinheiro.value, saldoReservado.value
                )
            )
        }
    }

    private fun tocar() {
        ultimaAtualizacao = Instant.now()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Carteira) return false
        return carteiraId == other.carteiraId
    }

    override fun hashCode(): Int = carteiraId.hashCode()

    override fun toString(): String =
        "${javaClass.simpleName}(carteiraId=$carteiraId, usuarioId=$usuarioId, " +
                "saldoDisponivel=${saldoDisponivel.value}, saldoReservado=${saldoReservado.value})"
}
