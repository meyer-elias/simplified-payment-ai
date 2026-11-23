package com.eliasmeyer.spai.app.adapter.web

import com.eliasmeyer.spai.core.application.ports.`in`.TransferenciaResultado
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirCommand
import java.math.BigDecimal
import java.time.Instant
import java.util.*

/** Contrato do desafio: `{ "value": 100.0, "payer": 4, "payee": 15 }`. */
data class TransferRequest(
    val value: BigDecimal? = null,
    val payer: Long? = null,
    val payee: Long? = null
) {
    private companion object {
        const val MAX_CASAS_DECIMAIS = 2
    }

    /** Valida o formato da requisição; as regras de negócio ficam no domínio. */
    fun toCommand(): TransferirCommand {
        val erros = buildMap {
            when {
                value == null -> put("value", "obrigatório")
                value.signum() <= 0 -> put("value", "deve ser maior que zero")
                value.stripTrailingZeros().scale() > MAX_CASAS_DECIMAIS ->
                    put("value", "deve ter no máximo $MAX_CASAS_DECIMAIS casas decimais")
            }
            validarId("payer", payer)
            validarId("payee", payee)
        }
        if (erros.isNotEmpty()) {
            throw RequisicaoInvalidaException(erros)
        }
        return TransferirCommand(valor = value!!, pagador = payer!!, recebedor = payee!!)
    }

    private fun MutableMap<String, String>.validarId(campo: String, valor: Long?) {
        when {
            valor == null -> put(campo, "obrigatório")
            valor <= 0 -> put(campo, "deve ser um identificador positivo")
        }
    }
}

data class TransferResponse(
    val id: UUID,
    val status: String,
    val value: BigDecimal,
    val payer: Long,
    val payee: Long,
    val updatedAt: Instant
) {
    companion object {
        fun from(resultado: TransferenciaResultado) = TransferResponse(
            id = resultado.id,
            status = resultado.status.name,
            value = resultado.valor,
            payer = resultado.pagador,
            payee = resultado.recebedor,
            updatedAt = resultado.atualizadaEm
        )
    }
}

class RequisicaoInvalidaException(val erros: Map<String, String>) :
    RuntimeException("Requisição inválida: $erros")
