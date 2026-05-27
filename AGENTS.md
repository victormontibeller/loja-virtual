# AGENTS.md - Loja Virtual

## Purpose
- Help coding agents ship safe, minimal changes in this Spring Boot REST API.
- Preserve the existing layered style: `controller -> service -> repository -> model` with explicit DTO/mapper boundaries.
- All agent responses to the developer must be in **PT-BR**.

---

## Stack and Runtime
- Java 21, Spring Boot 3.3.x, Spring Web, Spring Data JPA, Validation, Actuator (`pom.xml`).
- Spring Security (active) + JJWT 0.12.6 (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) — stateless JWT authentication.
- Lombok (annotation processing via `maven-compiler-plugin`) — used throughout with `@RequiredArgsConstructor`, `@Builder`, `@Getter`/`@Setter`.
- `spring-boot-devtools` present for development hot-reload.
- In-memory H2 is active by default; PostgreSQL config is present but commented (`src/main/resources/application.properties`).
- API base path is `/api` (`spring.mvc.servlet.path=/api`), so `@RequestMapping("/clientes")` serves under `/api/clientes`.
- OpenAPI 3 via `springdoc-openapi-starter-webmvc-ui`; UI at `/api/swagger-ui.html`, spec at `/api/v3/api-docs`.

---

## Spring Profiles

| Profile | Banco | Uso |
|---|---|---|
| `dev` (padrão) | H2 in-memory | Desenvolvimento local — ativado via `spring.profiles.active=dev` em `application.properties` |
| `prod` | PostgreSQL | Produção — ativar via `SPRING_PROFILES_ACTIVE=prod` |
| `test` | H2 in-memory isolado | Testes automatizados — ativar com `@ActiveProfiles("test")` |

**Variáveis de ambiente obrigatórias em `prod`:**
- `DB_URL` — ex: `jdbc:postgresql://localhost:5432/loja_virtual`
- `DB_USERNAME` / `DB_PASSWORD`
- `JWT_SECRET` — string hex ≥ 256 bits
- `JWT_EXPIRATION` — ms (opcional, padrão `86400000`)

## Developer Workflows
- Run app (dev): `./mvnw spring-boot:run`
- Run app (prod): `SPRING_PROFILES_ACTIVE=prod DB_URL=... DB_USERNAME=... DB_PASSWORD=... JWT_SECRET=... ./mvnw spring-boot:run`
- Run tests: `./mvnw test`
- Build jar: `./mvnw clean package`
- API docs UI: `/api/swagger-ui.html`; OpenAPI JSON: `/api/v3/api-docs`
- H2 console (dev only): `/api/h2-console`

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
| Config | `config/*.java` | CORS, OpenAPI, `SecurityConfig` (active), `JwtAuthenticationFilter` |
| Errors | `exception/` | `GlobalExceptionHandler`, `ErrorResponse`, custom exceptions |
| Auth model | `model/Usuario.java` + `UsuarioRepository` | `UserDetails` entity with `Role` enum (`ADMIN`/`USER`); optional `@OneToOne` to `Cliente` |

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

### Authentication Flow (`AuthService`)
- `POST /auth/register` — creates a `ROLE_USER` account, optionally linked to an existing `Cliente` via `clienteId`. Throws `EntityDuplicatedException` if `username` already exists or if `Cliente` already has a linked account. Returns `TokenDTO` (JWT + role + `clienteId`).
- `POST /auth/login` — authenticates via Spring `AuthenticationManager`, returns `TokenDTO`.
- `ROLE_ADMIN` accounts have no register endpoint — they must be seeded directly in the database.
- `AuthService` does **not** follow the class-level `@Transactional(readOnly=true)` pattern (no read path). `register` is `@Transactional`; `login` has no transaction annotation.
- `JwtService` is a Spring `@Service` (not a static utility). It reads `jwt.secret` and `jwt.expiration` from `application.properties`.
- `JwtAuthenticationFilter` lives in `config/` (not `service/`) — it is a Spring `@Component`.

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
- **Spring Security is active** (`SecurityConfig`). Stateless JWT via `JwtAuthenticationFilter` (Bearer token in `Authorization` header). Public endpoints: `/auth/login`, `/auth/register`, `/swagger-ui/**`, `/v3/api-docs/**`, `/h2-console/**`. `DELETE /**` requires `ROLE_ADMIN`; all other endpoints require any authenticated user.
- JWT config in `application.properties`: `jwt.secret` (≥256-bit hex string) and `jwt.expiration` (milliseconds, default `86400000` = 24 h). Both are required — the app will fail to start without them.

---

## Known Quirks (Current Code)
- **`pedido.setObservacao()` redundancy**: `PedidoService.criarPedido` calls `PedidoMapper.toEntity(dto)` (which already sets `observacao` via `updateEntity`) and then redundantly calls `pedido.setObservacao(pedidoDTO.observacao())` again. Safe but should be cleaned up.
- **XSS sinks still open**: `GlobalExceptionHandler` currently reflects `ex.getMessage()` from `EntityNotFoundException`, `EntityDuplicatedException`, `IllegalArgumentException`, `DataIntegrityViolationException`, and `Exception`. Pending replacement with safe fixed messages (see XSS Safety Rule above).
- **`EnderecoRepository.findByClienteId`**: unusual generic signature, not used by any service. Do not rely on it.
- **`EnderecoService.atualizarEndereco`**: fetches `Cliente` but does not reassign it to `Endereco` in the mapper/update flow. Not a regression — address before enabling address reassignment.
- **`AuthService.login` missing `@Transactional`**: unlike other services, `AuthService` has no class-level `@Transactional(readOnly = true)`. The `login` method has no transaction annotation. Intentional — the auth service is simple enough — but deviates from the project pattern.
- **Test coverage**: minimal (`LojaVirtualApplicationTests.contextLoads` only). Add focused service and controller tests when implementing business logic changes.
