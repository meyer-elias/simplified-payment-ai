package com.eliasmeyer.spai.app.adapter.authorizer

import com.eliasmeyer.spai.core.application.exception.AutorizadorIndisponivelException
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraFactory
import com.eliasmeyer.spai.core.domain.model.carteira.CarteiraId
import com.eliasmeyer.spai.core.domain.model.carteira.Dinheiro
import com.eliasmeyer.spai.core.domain.model.carteira.TipoConta
import com.eliasmeyer.spai.core.domain.model.transferencia.Transferencia
import com.eliasmeyer.spai.core.domain.model.usuario.UsuarioId
import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.options
import com.github.tomakehurst.wiremock.http.Fault
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.time.Duration
import java.time.Instant
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HttpAutorizadorClientTest {

    private val wiremock = WireMockServer(options().dynamicPort()).apply { start() }

    private val client = HttpAutorizadorClient(
        AutorizadorProperties(
            url = URI.create("${wiremock.baseUrl()}/api/v2/authorize"),
            connectTimeout = Duration.ofMillis(500),
            readTimeout = Duration.ofMillis(300)
        ),
        JsonMapper.builder().build()
    )

    private val transferencia = Transferencia.criar(
        carteira(TipoConta.COMUM), carteira(TipoConta.LOJISTA), Dinheiro.fromString("10.00")
    )

    private fun carteira(tipo: TipoConta) = CarteiraFactory.reconstituir(
        CarteiraId(), UsuarioId(), tipo, Dinheiro.fromString("100.00"), Dinheiro.zero(), Instant.now()
    )

    private fun responde(status: Int, body: String) = wiremock.stubFor(
        get(urlPathEqualTo("/api/v2/authorize")).willReturn(
            aResponse().withStatus(status).withHeader("Content-Type", "application/json").withBody(body)
        )
    )

    @BeforeEach
    fun reset() = wiremock.resetAll()

    @AfterAll
    fun stop() = wiremock.stop()

    @Test
    @DisplayName("200 com authorization=true: autorizada")
    fun shouldAuthorize() {
        wiremock.stubFor(
            get(urlPathEqualTo("/api/v2/authorize"))
                .willReturn(okJson("""{"status":"success","data":{"authorization":true}}"""))
        )

        assertTrue(client.isAuthorized(transferencia))
    }

    @Test
    @DisplayName("403 (resposta real do mock quando nega): não autorizada")
    fun shouldDenyOn403() {
        responde(403, """{"status":"fail","data":{"authorization":false}}""")

        assertFalse(client.isAuthorized(transferencia))
    }

    @Test
    @DisplayName("200 com authorization=false: não autorizada")
    fun shouldDenyWhenFlagIsFalse() {
        responde(200, """{"status":"success","data":{"authorization":false}}""")

        assertFalse(client.isAuthorized(transferencia))
    }

    @Test
    @DisplayName("5xx: autorizador indisponível")
    fun shouldFailOnServerError() {
        responde(502, "Bad Gateway")

        assertFailsWith<AutorizadorIndisponivelException> { client.isAuthorized(transferencia) }
    }

    @Test
    @DisplayName("Resposta lenta (acima do read timeout): autorizador indisponível")
    fun shouldFailOnTimeout() {
        wiremock.stubFor(
            get(urlPathEqualTo("/api/v2/authorize"))
                .willReturn(okJson("""{"data":{"authorization":true}}""").withFixedDelay(1_000))
        )

        assertFailsWith<AutorizadorIndisponivelException> { client.isAuthorized(transferencia) }
    }

    @Test
    @DisplayName("Conexão derrubada: autorizador indisponível")
    fun shouldFailOnConnectionReset() {
        wiremock.stubFor(
            get(urlPathEqualTo("/api/v2/authorize"))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER))
        )

        assertFailsWith<AutorizadorIndisponivelException> { client.isAuthorized(transferencia) }
    }

    @Test
    @DisplayName("Corpo inválido ou sem o campo: autorizador indisponível (nunca autoriza por engano)")
    fun shouldFailOnInvalidBody() {
        responde(200, "<html>oops</html>")
        assertFailsWith<AutorizadorIndisponivelException> { client.isAuthorized(transferencia) }

        responde(200, """{"status":"success"}""")
        assertFailsWith<AutorizadorIndisponivelException> { client.isAuthorized(transferencia) }
    }
}
