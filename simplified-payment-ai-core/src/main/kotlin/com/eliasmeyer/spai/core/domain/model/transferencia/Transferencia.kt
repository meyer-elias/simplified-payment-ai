package com.eliasmeyer.spai.core.domain.model.transferencia

import com.eliasmeyer.spai.core.domain.model.carteira.Carteira
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.carteira.SaldoInsuficienteException
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaCanceladaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaFalhadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaRealizadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.eventos.TransferenciaReservadaEvento
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferInvalidAmountException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferToYourselfException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferUnavailableException
import com.eliasmeyer.spai.core.domain.shared.AggregateRoot
import java.time.Instant

/**
 * Agregado de transferência entre duas carteiras.
 *
 * Fluxo esperado pela aplicação:
 * 1. [criar] + [reserve]: valida as regras e reserva o valor na carteira do pagador;
 * 2. consulta ao autorizador externo;
 * 3. [done] se autorizado, [cancel] se negado ou [fail] em erro técnico.
 *    Em [cancel] e [fail] o valor reservado volta para o pagador.
 */
class Transferencia private constructor(
    id: TransferenciaId,
    val payerWallet: Carteira,
    val receiverWallet: Carteira,
    val amount: Dinheiro,
    status: TransferenciaStatus,
    instantAt: Instant
) : AggregateRoot<TransferenciaId>(id) {

    private var state: TransferenciaState = TransferenciaState.of(status)

    val status: TransferenciaStatus
        get() = state.status

    var instantAt: Instant = instantAt
        private set

    companion object {
        fun criar(payerWallet: Carteira, receiverWallet: Carteira, amount: Dinheiro): Transferencia =
            Transferencia(
                TransferenciaId(), payerWallet, receiverWallet, amount,
                TransferenciaStatus.CREATED, Instant.now()
            )

        /** Reconstitui uma transferência persistida, sem disparar regras nem eventos. */
        fun reconstituir(
            id: TransferenciaId,
            payerWallet: Carteira,
            receiverWallet: Carteira,
            amount: Dinheiro,
            status: TransferenciaStatus,
            instantAt: Instant
        ): Transferencia = Transferencia(id, payerWallet, receiverWallet, amount, status, instantAt)
    }

    /** Chamado apenas pelos estados ([TransferenciaState]) ao realizar uma transição válida. */
    internal fun changeState(state: TransferenciaState) {
        this.state = state
        this.instantAt = Instant.now()
    }

    /**
     * Valida as regras de negócio e reserva o valor na carteira do pagador.
     *
     * Se o pagador não tiver saldo, a transferência vai para FAIL e a
     * [SaldoInsuficienteException] é propagada.
     */
    fun reserve() {
        validar()
        state.reserve(this)
        try {
            payerWallet.reservar(amount)
        } catch (e: SaldoInsuficienteException) {
            state.fail(this)
            registerEvent { TransferenciaFalhadaEvento(this) }
            throw e
        }
        registerEvent { TransferenciaReservadaEvento(this) }
    }

    /** Autorizada: efetiva o débito do pagador e credita o recebedor. */
    fun done() {
        state.done(this)
        payerWallet.confirmarReserva(amount)
        receiverWallet.creditar(amount)
        registerEvent { TransferenciaRealizadaEvento(this) }
    }

    /** Não autorizada: estorna o valor reservado para o pagador. */
    fun cancel() {
        state.cancel(this)
        payerWallet.cancelarReserva(amount)
        registerEvent { TransferenciaCanceladaEvento(this) }
    }

    /** Erro técnico (ex.: autorizador indisponível): estorna a reserva, se houver. */
    fun fail() {
        val tinhaReserva = status == TransferenciaStatus.BLOCKED
        state.fail(this)
        if (tinhaReserva) {
            payerWallet.cancelarReserva(amount)
        }
        registerEvent { TransferenciaFalhadaEvento(this) }
    }

    private fun validar() {
        if (payerWallet == receiverWallet) {
            throw TransferToYourselfException(
                String.format("Não é permitido realizar a transferência [%s] para si mesmo", id)
            )
        }

        if (amount.isZero()) {
            throw TransferInvalidAmountException(
                String.format("Transferência [%s] precisa de valor maior que zero", id)
            )
        }

        if (!payerWallet.podeEnviarDinheiro()) {
            throw TransferUnavailableException("Lojista não pode transferir valor")
        }
    }

    override fun toString(): String =
        "Transferencia(id=$id, payer=${payerWallet.carteiraId}, receiver=${receiverWallet.carteiraId}, " +
                "amount=${amount.value}, status=$status, instantAt=$instantAt)"
}
