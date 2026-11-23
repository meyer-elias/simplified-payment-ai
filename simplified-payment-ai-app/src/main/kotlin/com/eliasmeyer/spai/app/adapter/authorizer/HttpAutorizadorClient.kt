package com.eliasmeyer.spai.app.adapter.authorizer

import com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.ports.out.transferencia.TransferenciaAutorizadorOutputPort
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper
import java.net.http.HttpClient

/**
 * Cliente do autorizador externo (`GET /api/v2/authorize`).
 *
 * | Resposta                                     | Resultado                          |
 * |----------------------------------------------|------------------------------------|
 * | 2xx com `data.authorization = true`          | autorizada                         |
 * | 403, ou 2xx com `data.authorization = false` | negada                             |
 * | timeout, erro de rede, 5xx, corpo inválido   | [AutorizadorIndisponivelException] |
 */
@Component
class HttpAutorizadorClient(
    private val properties: AutorizadorProperties,
    private val jsonMapper: JsonMapper
) : TransferenciaAutorizadorOutputPort {

    private val log = LoggerFactory.getLogger(javaClass)

    private val restClient: RestClient = RestClient.builder()
        .requestFactory(
            JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(properties.connectTimeout).build()
            ).apply { setReadTimeout(properties.readTimeout) }
        )
        .build()

    override fun isAuthorized(transferencia: Transferencia): Boolean {
        val (status, body) = try {
            restClient.get()
                .uri(properties.url)
                .exchange { _, response -> response.statusCode to response.body.readAllBytes() }
        } catch (e: RestClientException) {
            throw AutorizadorIndisponivelException("Falha de comunicação com o autorizador", e)
        }

        log.debug("Autorizador respondeu {} para a transferência {}", status, transferencia.id.asString())

        if (status.value() == HttpStatus.FORBIDDEN.value()) {
            return false
        }
        if (!status.is2xxSuccessful) {
            throw AutorizadorIndisponivelException("Autorizador respondeu com status ${status.value()}")
        }

        val authorization = try {
            jsonMapper.readTree(body).path("data").path("authorization")
        } catch (e: JacksonException) {
            throw AutorizadorIndisponivelException("Resposta inválida do autorizador", e)
        }
        if (!authorization.isBoolean) {
            throw AutorizadorIndisponivelException("Resposta do autorizador sem o campo data.authorization")
        }
        return authorization.booleanValue()
    }
}
