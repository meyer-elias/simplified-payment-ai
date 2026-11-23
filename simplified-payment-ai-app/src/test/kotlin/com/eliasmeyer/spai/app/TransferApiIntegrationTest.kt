package com.eliasmeyer.spai.app

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.options
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.postgresql.PostgreSQLContainer
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.*
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Teste ponta a ponta: HTTP real -> controller -> caso de uso -> PostgreSQL real (Testcontainers),
 * com o autorizador externo simulado pelo WireMock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransferApiIntegrationTest {

    companion object {
        private val postgres = PostgreSQLContainer("postgres:16-alpine").apply { start() }
        private val autorizador = WireMockServer(options().dynamicPort()).apply { start() }

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
            registry.add("spai.autorizador.url") { "${autorizador.baseUrl()}/api/v2/authorize" }
            registry.add("spai.autorizador.read-timeout") { "500ms" }
        }
    }

    @Value("\${local.server.port}")
    private var port: Int = 0

    @Autowired
    private lateinit var jdbc: JdbcClient

    private val http = HttpClient.newHttpClient()
    private val json = JsonMapper.builder().build()

    private data class Resposta(val status: Int, val body: JsonNode, val headers: Map<String, List<String>>)

    // ---------- helpers ----------

    private fun autorizadorResponde(status: Int, autorizado: Boolean) = autorizador.stubFor(
        get(urlPathEqualTo("/api/v2/authorize")).willReturn(
            aResponse().withStatus(status).withHeader("Content-Type", "application/json")
                .withBody("""{"status":"x","data":{"authorization":$autorizado}}""")
        )
    )

    private fun autoriza() = autorizador.stubFor(
        get(urlPathEqualTo("/api/v2/authorize")).willReturn(okJson("""{"data":{"authorization":true}}"""))
    )

    /** Cria usuário + carteira e devolve o código público (payer/payee). */
    private fun usuario(tipo: String, saldo: String): Long {
        val usuarioId = UUID.randomUUID()
        val codigo = jdbc.sql(
            """
            INSERT INTO usuarios (id, nome, documento, email, tipo)
            VALUES (:id, 'Usuário Teste', :documento, :email, :tipo)
            RETURNING codigo
            """
        )
            .param("id", usuarioId)
            .param("documento", Random.nextLong(10_000_000_000_000).toString().padStart(14, '0'))
            .param("email", "$usuarioId@teste.com")
            .param("tipo", tipo)
            .query(Long::class.java)
            .single()

        jdbc.sql(
            """
            INSERT INTO carteiras (id, usuario_id, tipo_conta, saldo_disponivel)
            VALUES (:id, :usuarioId, :tipo, :saldo)
            """
        )
            .param("id", UUID.randomUUID())
            .param("usuarioId", usuarioId)
            .param("tipo", tipo)
            .param("saldo", BigDecimal(saldo))
            .update()
        return codigo
    }

    private fun comum(saldo: String = "100.00") = usuario("COMUM", saldo)
    private fun lojista(saldo: String = "0.00") = usuario("LOJISTA", saldo)

    private fun saldos(codigo: Long): Pair<BigDecimal, BigDecimal> = jdbc.sql(
        """
        SELECT c.saldo_disponivel, c.saldo_reservado
          FROM carteiras c JOIN usuarios u ON u.id = c.usuario_id
         WHERE u.codigo = :codigo
        """
    )
        .param("codigo", codigo)
        .query { rs, _ -> rs.getBigDecimal(1) to rs.getBigDecimal(2) }
        .single()

    private fun disponivel(codigo: Long) = saldos(codigo).first

    private fun statusNoBanco(id: String): String =
        jdbc.sql("SELECT status FROM transferencias WHERE id = :id")
            .param("id", UUID.fromString(id)).query(String::class.java).single()

    private fun ultimoStatusDoPagador(codigo: Long): String = jdbc.sql(
        """
        SELECT t.status FROM transferencias t
          JOIN carteiras c ON c.id = t.carteira_origem_id
          JOIN usuarios u ON u.id = c.usuario_id
         WHERE u.codigo = :codigo
         ORDER BY t.atualizada_em DESC LIMIT 1
        """
    ).param("codigo", codigo).query(String::class.java).single()

    private fun eventos(transferenciaId: String): List<String> = jdbc.sql(
        "SELECT event_type FROM outbox_eventos WHERE aggregate_id = :id ORDER BY ocorrido_em"
    ).param("id", UUID.fromString(transferenciaId)).query(String::class.java).list().filterNotNull()

    private fun post(body: String): Resposta = enviar(
        HttpRequest.newBuilder(URI.create("http://localhost:$port/transfer"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
    )

    private fun transferir(valor: String, payer: Long, payee: Long) =
        post("""{"value": $valor, "payer": $payer, "payee": $payee}""")

    private fun getTransfer(id: String) =
        enviar(HttpRequest.newBuilder(URI.create("http://localhost:$port/transfer/$id")).GET().build())

    private fun enviar(request: HttpRequest): Resposta {
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        val body = if (response.body().isBlank()) json.createObjectNode() else json.readTree(response.body())
        return Resposta(response.statusCode(), body, response.headers().map())
    }

    @BeforeEach
    fun reset() = autorizador.resetAll()

    // ---------- cenários ----------

    @Test
    @DisplayName("201: transfere, persiste DONE, grava eventos no outbox e expõe em GET /transfer/{id}")
    fun shouldTransfer() {
        autoriza()
        val payer = comum("100.00")
        val payee = lojista("10.00")

        val resposta = transferir("40.5", payer, payee)

        assertEquals(201, resposta.status)
        val id = resposta.body.path("id").asString()
        assertEquals("DONE", resposta.body.path("status").asString())
        assertEquals(0, BigDecimal("40.50").compareTo(resposta.body.path("value").decimalValue()))
        assertEquals(payer, resposta.body.path("payer").longValue())
        assertEquals(payee, resposta.body.path("payee").longValue())
        assertTrue(resposta.headers.getValue("location").single().endsWith("/transfer/$id"))

        assertEquals(BigDecimal("59.50") to BigDecimal("0.00"), saldos(payer))
        assertEquals(BigDecimal("50.50"), disponivel(payee))
        assertEquals("DONE", statusNoBanco(id))
        assertEquals(listOf("TransferenciaReservadaEvento", "TransferenciaRealizadaEvento"), eventos(id))

        val consulta = getTransfer(id)
        assertEquals(200, consulta.status)
        assertEquals("DONE", consulta.body.path("status").asString())
        assertEquals(payer, consulta.body.path("payer").longValue())
    }

    @Test
    @DisplayName("Usuário comum também pode transferir para outro usuário comum")
    fun shouldTransferBetweenCommonUsers() {
        autoriza()
        val payer = comum("10.00")
        val payee = comum("0.00")

        assertEquals(201, transferir("10", payer, payee).status)
        assertEquals(BigDecimal("0.00"), disponivel(payer))
        assertEquals(BigDecimal("10.00"), disponivel(payee))
    }

    @Nested
    @DisplayName("Autorizador")
    inner class Autorizador {

        @Test
        @DisplayName("403 do autorizador: 403, transferência CANCEL e dinheiro de volta ao pagador")
        fun shouldRefundWhenDenied() {
            autorizadorResponde(403, autorizado = false)
            val payer = comum("100.00")
            val payee = lojista("0.00")

            val resposta = transferir("40", payer, payee)

            assertEquals(403, resposta.status)
            assertEquals("TRANSFERENCIA_NAO_AUTORIZADA", resposta.body.path("code").asString())
            assertEquals(BigDecimal("100.00") to BigDecimal("0.00"), saldos(payer))
            assertEquals(BigDecimal("0.00"), disponivel(payee))
            assertEquals("CANCEL", ultimoStatusDoPagador(payer))
        }

        @Test
        @DisplayName("Autorizador fora do ar: 503 com Retry-After, transferência FAIL e dinheiro de volta")
        fun shouldRefundWhenAuthorizerIsDown() {
            autorizador.stubFor(get(urlPathEqualTo("/api/v2/authorize")).willReturn(aResponse().withStatus(500)))
            val payer = comum("100.00")
            val payee = lojista("0.00")

            val resposta = transferir("40", payer, payee)

            assertEquals(503, resposta.status)
            assertEquals("AUTORIZADOR_INDISPONIVEL", resposta.body.path("code").asString())
            assertEquals(listOf("5"), resposta.headers["retry-after"])
            assertEquals(BigDecimal("100.00") to BigDecimal("0.00"), saldos(payer))
            assertEquals(BigDecimal("0.00"), disponivel(payee))
            assertEquals("FAIL", ultimoStatusDoPagador(payer))
        }

        @Test
        @DisplayName("Autorizador lento (timeout): 503 e dinheiro de volta")
        fun shouldRefundOnTimeout() {
            autorizador.stubFor(
                get(urlPathEqualTo("/api/v2/authorize"))
                    .willReturn(okJson("""{"data":{"authorization":true}}""").withFixedDelay(2_000))
            )
            val payer = comum("100.00")

            assertEquals(503, transferir("40", payer, lojista()).status)
            assertEquals(BigDecimal("100.00") to BigDecimal("0.00"), saldos(payer))
        }
    }

    @Nested
    @DisplayName("Regras de negócio (422) - o autorizador não é chamado")
    inner class RegrasDeNegocio {

        @Test
        @DisplayName("Saldo insuficiente")
        fun insufficientBalance() {
            autoriza()
            val payer = comum("10.00")

            val resposta = transferir("10.01", payer, lojista())

            assertEquals(422, resposta.status)
            assertEquals("SALDO_INSUFICIENTE", resposta.body.path("code").asString())
            assertEquals(BigDecimal("10.00") to BigDecimal("0.00"), saldos(payer))
            assertEquals(0, autorizador.allServeEvents.size)
        }

        @Test
        @DisplayName("Lojista não envia dinheiro")
        fun merchantCannotSend() {
            val payer = lojista("500.00")

            val resposta = transferir("10", payer, comum())

            assertEquals(422, resposta.status)
            assertEquals("PAGADOR_NAO_PODE_ENVIAR", resposta.body.path("code").asString())
            assertEquals(BigDecimal("500.00"), disponivel(payer))
        }

        @Test
        @DisplayName("Transferência para si mesmo")
        fun toYourself() {
            val payer = comum()

            val resposta = transferir("10", payer, payer)

            assertEquals(422, resposta.status)
            assertEquals("TRANSFERENCIA_PARA_SI_MESMO", resposta.body.path("code").asString())
        }

        @Test
        @DisplayName("Pagador ou recebedor inexistente")
        fun unknownUser() {
            val resposta = transferir("10", comum(), Long.MAX_VALUE)

            assertEquals(422, resposta.status)
            assertEquals("USUARIO_NAO_ENCONTRADO", resposta.body.path("code").asString())
        }
    }

    @Nested
    @DisplayName("Requisição inválida (400)")
    inner class RequisicaoInvalida {

        @Test
        @DisplayName("Campos ausentes ou inválidos retornam a lista de erros")
        fun invalidFields() {
            val resposta = post("""{"value": -1, "payer": 0}""")

            assertEquals(400, resposta.status)
            assertEquals("REQUISICAO_INVALIDA", resposta.body.path("code").asString())
            val erros = resposta.body.path("errors")
            assertTrue(erros.has("value"))
            assertTrue(erros.has("payer"))
            assertTrue(erros.has("payee"))
        }

        @Test
        @DisplayName("Mais de 2 casas decimais")
        fun tooManyDecimals() {
            val resposta = transferir("10.001", comum(), lojista())

            assertEquals(400, resposta.status)
            assertTrue(resposta.body.path("errors").has("value"))
        }

        @Test
        @DisplayName("JSON malformado")
        fun malformedJson() {
            assertEquals(400, post("""{"value": 10, "payer": """).status)
        }

        @Test
        @DisplayName("GET com id inválido ou inexistente")
        fun invalidOrUnknownId() {
            assertEquals(400, getTransfer("nao-e-uuid").status)
            assertEquals(404, getTransfer(UUID.randomUUID().toString()).status)
        }
    }

    @Test
    @DisplayName("Concorrência: 10 transferências simultâneas de 100 com saldo 500 -> exatamente 5 passam")
    fun shouldNotDoubleSpendUnderConcurrency() {
        autoriza()
        val payer = comum("500.00")
        val payee = lojista("0.00")

        val executor = Executors.newFixedThreadPool(10)
        val status = try {
            executor.invokeAll(List(10) { Callable { transferir("100", payer, payee).status } }).map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertEquals(5, status.count { it == 201 }, "status recebidos: $status")
        assertEquals(5, status.count { it == 422 }, "status recebidos: $status")
        assertEquals(BigDecimal("0.00") to BigDecimal("0.00"), saldos(payer))
        assertEquals(BigDecimal("500.00"), disponivel(payee))
    }
}
