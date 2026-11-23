package com.eliasmeyer.spai.app.adapter.web

import com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
import com.eliasmeyer.spai.core.application.exception.CarteiraNaoEncontradaException
import com.eliasmeyer.spai.core.application.exception.TransferenciaNaoAutorizadaException
import com.eliasmeyer.spai.core.application.exception.TransferenciaNaoEncontradaException
import com.eliasmeyer.spai.core.domain.model.carteira.SaldoInsuficienteException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferInvalidAmountException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferToYourselfException
import com.eliasmeyer.spai.core.domain.model.transferencia.exception.TransferUnavailableException
import com.eliasmeyer.spai.core.domain.shared.DomainException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/**
 * Converte exceções em respostas RFC 9457 (`application/problem+json`), cada uma com um `code`
 * estável para o cliente. O `detail` não expõe ids internos nem stack traces.
 * Erros de formato tratados pelo Spring (JSON malformado, UUID inválido) ficam com
 * [ResponseEntityExceptionHandler].
 */
@RestControllerAdvice
class ApiExceptionHandler : ResponseEntityExceptionHandler() {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(RequisicaoInvalidaException::class)
    fun requisicaoInvalida(e: RequisicaoInvalidaException) =
        problem(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA", "A requisição contém campos inválidos")
            .also { it.body!!.setProperty("errors", e.erros) }

    @ExceptionHandler(CarteiraNaoEncontradaException::class)
    fun carteiraNaoEncontrada(e: CarteiraNaoEncontradaException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "USUARIO_NAO_ENCONTRADO", e.message)

    @ExceptionHandler(TransferenciaNaoEncontradaException::class)
    fun transferenciaNaoEncontrada(e: TransferenciaNaoEncontradaException) =
        problem(HttpStatus.NOT_FOUND, "TRANSFERENCIA_NAO_ENCONTRADA", e.message)

    @ExceptionHandler(SaldoInsuficienteException::class)
    fun saldoInsuficiente(e: SaldoInsuficienteException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "SALDO_INSUFICIENTE", "Saldo insuficiente para a transferência")

    @ExceptionHandler(TransferToYourselfException::class)
    fun paraSiMesmo(e: TransferToYourselfException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "TRANSFERENCIA_PARA_SI_MESMO", "Pagador e recebedor devem ser diferentes")

    @ExceptionHandler(TransferUnavailableException::class)
    fun lojistaNaoEnvia(e: TransferUnavailableException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "PAGADOR_NAO_PODE_ENVIAR", "Lojistas não podem enviar dinheiro")

    @ExceptionHandler(TransferInvalidAmountException::class)
    fun valorInvalido(e: TransferInvalidAmountException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "VALOR_INVALIDO", "O valor deve ser maior que zero")

    @ExceptionHandler(DomainException::class)
    fun regraDeNegocio(e: DomainException) =
        problem(HttpStatus.UNPROCESSABLE_CONTENT, "REGRA_DE_NEGOCIO_VIOLADA", e.message)

    @ExceptionHandler(TransferenciaNaoAutorizadaException::class)
    fun naoAutorizada(e: TransferenciaNaoAutorizadaException) =
        problem(HttpStatus.FORBIDDEN, "TRANSFERENCIA_NAO_AUTORIZADA", "Transferência não autorizada")

    @ExceptionHandler(AutorizadorIndisponivelException::class)
    fun autorizadorIndisponivel(e: AutorizadorIndisponivelException): ResponseEntity<ProblemDetail> {
        val response = problem(
            HttpStatus.SERVICE_UNAVAILABLE,
            "AUTORIZADOR_INDISPONIVEL",
            "Serviço autorizador indisponível; o valor não foi debitado. Tente novamente."
        )
        return ResponseEntity.status(response.statusCode)
            .header(HttpHeaders.RETRY_AFTER, "5")
            .body(response.body)
    }

    @ExceptionHandler(Exception::class)
    fun erroInesperado(e: Exception): ResponseEntity<ProblemDetail> {
        log.error("Erro inesperado", e)
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Erro interno inesperado")
    }

    private fun problem(status: HttpStatus, code: String, detail: String?): ResponseEntity<ProblemDetail> {
        val problem = ProblemDetail.forStatusAndDetail(status, detail ?: status.reasonPhrase)
        problem.setProperty("code", code)
        return ResponseEntity.status(status).body(problem)
    }
}
