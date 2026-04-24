# AGENTS.md - Loja Virtual

## Purpose
- Help coding agents ship safe, minimal changes in this Spring Boot REST API.
- Preserve the existing layered style: `controller -> service -> repository -> model` with explicit DTO/mapper boundaries.
- All agent responses to the developer must be in **PT-BR**.

---

## Stack and Runtime
- Java 21, Spring Boot 3.3.x, Spring Web, Spring Data JPA, Validation, Actuator (`pom.xml`).
- In-memory H2 is active by default; PostgreSQL config is present but commented (`src/main/resources/application.properties`).
- API base path is `/api` (`spring.mvc.servlet.path=/api`), so `@RequestMapping("/clientes")` serves under `/api/clientes`.
- OpenAPI 3 via `springdoc-openapi-starter-webmvc-ui`; UI at `/api/swagger-ui.html`, spec at `/api/v3/api-docs`.

---

## Developer Workflows
- Run app: `./mvnw spring-boot:run`
- Run tests: `./mvnw test`
- Build jar: `./mvnw clean package`
- API docs UI: `/api/swagger-ui.html`; OpenAPI JSON: `/api/v3/api-docs`
- H2 console: `/api/h2-console`

---

## Architecture Map
```
controller  →  service  →  repository  →  model (entity/enum)
                 ↕
              dto / mapper
                 ↕
            exception (GlobalExceptionHandler + ErrorResponse)
```
| Layer | Path | Role |
|---|---|---|
| HTTP | `controller/*Controller.java` | Input validation, HTTP semantics |
| Business | `service/*Service.java` | Rules, transactions, orchestration |
| Persistence | `repository/*Repository.java` | Spring Data JPA |
| Model | `model/**` | JPA entities + enums |
| Contract | `dto/*.java` | API input/output (Java records) |
| Mapping | `mapper/*.java` | Static utility classes, no Spring beans |
| Config | `config/*.java` | CORS, OpenAPI, Security (placeholder) |
| Errors | `exception/` | `GlobalExceptionHandler`, `ErrorResponse`, custom exceptions |

---

## Project-Specific Conventions — **Follow These**

### DTOs
- All DTOs are Java `record`s.
- Always annotate with `@JsonIgnoreProperties(ignoreUnknown = false)` — reject unknown fields from client.
- Backend-computed fields (calculated or set by service logic) **must** be annotated with:
  ```java
  @JsonProperty(access = JsonProperty.Access.READ_ONLY)
  @Schema(accessMode = Schema.AccessMode.READ_ONLY)
  ```
  Examples: `id`, `codigo`, `nomeCliente`, `statusPedido`, `dataPedido`, `valorTotal`, `descricaoProduto`, `precoUnitario`, `subtotal`.
- Input fields receive Jakarta Bean Validation annotations (`@NotNull`, `@Positive`, `@Size`, etc.).
- **Price integrity rule**: `precoUnitario` in `ItemPedidoDTO` is READ_ONLY — it is always sourced from `Produto.preco` inside the mapper (`ItemPedidoMapper.toEntity`). The client can never override a product's price.

### Controllers
- Use `ResponseEntity<T>` for all return types.
- Apply `@Valid` on all `@RequestBody` parameters.
- POST endpoints return `201 Created` with a `Location` header pointing to the new resource.
- Paginated list endpoints use `Pageable` with `@PageableDefault`; global pagination defaults are also set in `application.properties`.
- Annotate controllers with `@Tag`, methods with `@Operation` and `@ApiResponses` (springdoc).

### Services
- Class-level `@Transactional(readOnly = true)`; write methods override with `@Transactional`.
- Throw `EntityNotFoundException` for: entity not found by ID, empty page/list results.
- Throw `EntityDuplicatedException` for: duplicate business keys (CPF, family code, product code).
- Throw `IllegalArgumentException` for: invalid state transitions or business rule violations.
- Business fields (status, total, order code, dates) are set **exclusively in the service**, never in controllers or mappers.

### Mappers
- Static utility classes (`final` class, private constructor). They are **not** Spring beans.
- `toDTO(entity)` — converts entity to DTO for the API response.
- `toEntity(dto)` — creates a new entity and delegates to `updateEntity`.
- `updateEntity(entity, dto)` — updates **only editable business fields** on an existing entity. Fields governed by business rules (status, computed totals, codes, dates) are **never** set here.
- Mappers do **not** access repositories. Any association resolution (e.g., loading a `Produto` by ID) is done in the service before calling the mapper.

---

## Cross-Component Flows You Must Respect

### Order Creation (`PedidoService.criarPedido`)
1. Resolve `Cliente` and `Endereco` via repositories (throw `EntityNotFoundException` if missing).
2. Call `PedidoMapper.toEntity(dto)` — sets only `observacao`.
3. Set `codigo` (format `PED-XXXXXXXX`), `cliente`, `enderecoEntrega`, `statusPedido = PENDENTE` in the service.
4. For each `ItemPedidoDTO`: resolve `Produto` → call `ItemPedidoMapper.toEntity(itemDTO, pedido, produto)` → `produto.getPreco()` is used as `precoUnitario`.
5. Call `pedido.calcularValorTotal()` after all items are added.
6. **Note**: calling `pedido.setObservacao()` after `PedidoMapper.toEntity(dto)` is redundant — `updateEntity` already sets it. This is a known quirk.

### Payment Registration (`PagamentoService.registrarPagamento`)
- One payment per order — reject if payment already exists.
- Reject if order is `CANCELADO`.
- Set payment status to `APROVADO`; move order to `CONFIRMADO`.

### Payment Refund (`PagamentoService.estornarPagamento`)
- Set payment status to `ESTORNADO`; force order to `CANCELADO`.

### Order Status Transitions (`PedidoService.validarTransicaoStatus`)
Allowed transitions only:
- `PENDENTE` → `CONFIRMADO` or `CANCELADO`
- `CONFIRMADO` → `ENVIADO` or `CANCELADO`
- `ENVIADO` → `ENTREGUE`
- `CANCELADO` → *(terminal, no transitions)*
- `ENTREGUE` → *(terminal, no transitions)*

**Do not bypass `validarTransicaoStatus`.** Direct `setStatusPedido` calls without validation are forbidden outside of controlled service paths (order creation, payment flows).

---

## Error and API Behavior

### ErrorResponse Contract
```json
{
  "timestamp": "2026-04-24T10:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Recurso não encontrado.",
  "path": "uri=/api/clientes/99"
}
```
Fields: `timestamp` (auto-set), `status` (HTTP code), `error` (HTTP reason phrase), `message` (safe PT-BR message), `path` (from `request.getDescription(false)`).

### XSS Safety Rule — **Critical**
`GlobalExceptionHandler` **must never reflect raw `ex.getMessage()` into the response** for exceptions whose message may contain user-controlled input.

| Exception | Risk | Required behavior |
|---|---|---|
| `EntityNotFoundException` | ID value from user in message | Use fixed PT-BR message e.g. *"Recurso não encontrado."* |
| `EntityDuplicatedException` | Business key (CPF, code) echoed | Use fixed PT-BR message e.g. *"Registro duplicado."* |
| `IllegalArgumentException` | Developer message may leak internals | Use fixed PT-BR message e.g. *"Operação inválida."* |
| `DataIntegrityViolationException` | SQL detail in `getRootCause()` | Use fixed PT-BR message e.g. *"Violação de integridade de dados."* |
| `Exception` (generic) | Stack trace / internal details | Always use *"Erro interno. Tente novamente mais tarde."* |
| `MethodArgumentNotValidException` | Field name + constraint message (framework-generated) | **Safe** — may be included as-is |
| `ConstraintViolationException` | Constraint message (framework-generated) | **Safe** — may be included as-is |
| `HttpMessageNotReadableException` | Raw Jackson message | Use fixed PT-BR message e.g. *"JSON mal formatado ou campo inválido."* |

### Enums
- Invalid enum values are normalized via `@JsonCreator` (uppercase-tolerant, custom PT-BR error message).

---

## Integration and Config Notes
- CORS allows local front-end ports 3000, 4200, 5173 (`CorsConfig`).
- OpenAPI metadata and server URL configured in `OpenApiConfig`. There is no `SwaggerConfig` — do not create one.
- `SecurityConfig` is a placeholder; Spring Security starter is commented out in `pom.xml`.

---

## Known Quirks (Current Code)
- **`pedido.setObservacao()` redundancy**: `PedidoService.criarPedido` calls `PedidoMapper.toEntity(dto)` (which already sets `observacao` via `updateEntity`) and then redundantly calls `pedido.setObservacao(pedidoDTO.observacao())` again. Safe but should be cleaned up.
- **XSS sinks still open**: `GlobalExceptionHandler` currently reflects `ex.getMessage()` from `EntityNotFoundException`, `EntityDuplicatedException`, `IllegalArgumentException`, `DataIntegrityViolationException`, and `Exception`. Pending replacement with safe fixed messages (see XSS Safety Rule above).
- **`EnderecoRepository.findByClienteId`**: unusual generic signature, not used by any service. Do not rely on it.
- **`EnderecoService.atualizarEndereco`**: fetches `Cliente` but does not reassign it to `Endereco` in the mapper/update flow. Not a regression — address before enabling address reassignment.
- **Test coverage**: minimal (`LojaVirtualApplicationTests.contextLoads` only). Add focused service and controller tests when implementing business logic changes.
