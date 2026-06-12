package com.eliasmeyer.spai.core.domain.model.carteira

import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import java.time.OffsetDateTime

abstract class Carteira(
    protected val carteiraId: CarteiraId,
    protected val usuarioId: UsuarioId,
    protected var saldoDisponivel: Dinheiro,
    protected var saldoReservado: Dinheiro,
    protected val tipoConta: TipoConta,
    protected var ultimaAtualizacao: OffsetDateTime = OffsetDateTime.now()
) {
    internal constructor(
        usuarioId: UsuarioId,
        saldoDisponivel: Dinheiro,
        tipoConta: TipoConta
    ) : this(CarteiraId(), usuarioId, saldoDisponivel, Dinheiro.zero(), tipoConta)

    fun podeEnviarDinheiro(): Boolean {
        return temSaldo() &&
                tipoConta == TipoConta.COMUM
    }

    fun creditar(dinheiro: Dinheiro) {
        saldoDisponivel += dinheiro
        ultimaAtualizacao = OffsetDateTime.now()
        return
    }

    fun reservar(dinheiro: Dinheiro) {
        if (saldoDisponivel.isLessThan(dinheiro)) {
            throw SaldoInsuficienteException(
                String.format("Usuário [%s] sem saldo financeiro.", usuarioId)
            )
        }
        saldoDisponivel.minus(dinheiro)
        saldoReservado.plus(dinheiro)
        ultimaAtualizacao = OffsetDateTime.now()
    }

    fun temSaldo(): Boolean {
        return this.saldoDisponivel.isGreaterThan(Dinheiro.zero())
    }

    internal fun confirmarReserva(dinheiro: Dinheiro) {
        saldoReservado -= dinheiro
        ultimaAtualizacao = OffsetDateTime.now()
    }

    internal fun cancelarReserva(dinheiro: Dinheiro) {
        saldoReservado -= dinheiro
        saldoDisponivel += dinheiro
        ultimaAtualizacao = OffsetDateTime.now()
    }
}