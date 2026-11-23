# Simplified Payment AI

API de transferências entre usuários comuns e lojistas, em Kotlin + Spring Boot, PostgreSQL e Docker.

## Como rodar

```bash
docker-compose up -d --build      # sobe PostgreSQL (porta 5433) e a API (porta 8080)
```

A base já sobe com usuários de demonstração (`db/seed`):

| Código | Tipo    | Saldo inicial |
|-------:|---------|--------------:|
| 1      | COMUM   | 500,00        |
| 2      | COMUM   | 50,00         |
| 4      | COMUM   | 1000,00       |
| 15     | LOJISTA | 0,00          |
| 16     | LOJISTA | 250,00        |

```bash
curl -i -X POST localhost:8080/transfer \
  -H 'Content-Type: application/json' \
  -d '{"value": 100.0, "payer": 4, "payee": 15}'
```

## API

| Método | Rota             | Descrição                         |
|--------|------------------|-----------------------------------|
| POST   | `/transfer`      | Realiza a transferência           |
| GET    | `/transfer/{id}` | Consulta uma transferência        |
| GET    | `/actuator/health` | Saúde da aplicação (liveness/readiness) |

Erros seguem a RFC 9457 (`application/problem+json`) com um campo `code` estável:

| HTTP | `code`                          | Quando                                         |
|------|---------------------------------|------------------------------------------------|
| 201  | –                               | Transferência concluída (`status: DONE`)       |
| 400  | `REQUISICAO_INVALIDA`           | Campos ausentes, valor ≤ 0, > 2 casas decimais |
| 403  | `TRANSFERENCIA_NAO_AUTORIZADA`  | Autorizador negou; valor devolvido ao pagador  |
| 422  | `SALDO_INSUFICIENTE`            | Pagador sem saldo                              |
| 422  | `PAGADOR_NAO_PODE_ENVIAR`       | Lojista tentando enviar                        |
| 422  | `TRANSFERENCIA_PARA_SI_MESMO`   | `payer == payee`                               |
| 422  | `USUARIO_NAO_ENCONTRADO`        | `payer` ou `payee` inexistente                 |
| 503  | `AUTORIZADOR_INDISPONIVEL`      | Timeout/erro no autorizador; valor devolvido   |

## Arquitetura

Arquitetura hexagonal em dois módulos Gradle:

- **`simplified-payment-ai-core`**: domínio e casos de uso em Kotlin puro, sem framework.
  - `domain`: agregados `Carteira` e `Transferencia` (state pattern), value objects, eventos e portas de saída.
  - `application`: `TransferirService`, `ConsultarTransferenciaService`, portas de entrada/saída, outbox.
- **`simplified-payment-ai-app`**: adaptadores e composição com Spring Boot.
  - `adapter/web`: controller REST, DTOs e tratamento de erros.
  - `adapter/persistence`: repositórios com `JdbcClient` (SQL explícito, sem JPA) e Flyway.
  - `adapter/authorizer`: cliente HTTP do autorizador, com timeouts.
  - `config/UseCaseConfig`: monta os casos de uso do core (composition root).

### Fluxo da transferência

```
POST /transfer
  └─ tx 1: SELECT ... FOR UPDATE na carteira do pagador
           valida regras → reserva o valor (disponível → reservado) → status BLOCKED
  └─ GET autorizador (fora de transação: nenhum lock preso durante o HTTP)
  └─ tx 2: bloqueia transferência + carteiras (ordem fixa por id, sem deadlock)
           autorizado → DONE   (debita reservado, credita recebedor)
           negado     → CANCEL (estorna para o pagador)        → 403
           erro       → FAIL   (estorna para o pagador)        → 503
```

Cada transação grava os eventos de domínio em `outbox_eventos` (transactional outbox),
que servirá de base para a notificação assíncrona do recebedor.

Garantias de consistência:

- lock pessimista por carteira: sem gasto duplo sob concorrência (há teste com 10 requisições simultâneas);
- `CHECK (saldo >= 0)` no banco como última linha de defesa;
- o dinheiro reservado nunca fica disponível para outra transferência enquanto aguarda o autorizador.

## Testes

```bash
./gradlew test    # requer Docker (Testcontainers sobe um PostgreSQL)
```

- **core**: testes de unidade do domínio e do `TransferirService`, com fakes em memória.
- **app**: cliente do autorizador com WireMock (403, 5xx, timeout, corpo inválido) e testes
  ponta a ponta (HTTP → PostgreSQL real) cobrindo sucesso, estorno, regras, validação e concorrência.

## Próximos passos

- Relay do outbox para um broker e envio de notificação (`POST /notify`) com retry/DLQ.
- Job de reconciliação para transferências presas em `BLOCKED` (ex.: queda entre as transações).
- Chave de idempotência (`Idempotency-Key`) no `POST /transfer`.
- Circuit breaker no autorizador, métricas/tracing e pipeline de CI.
