# GitHub Copilot Instructions — Loja Virtual

## Language Rule (Critical)
**Always respond in PT-BR**, regardless of the language of the question or code comments.

---

## Project Context
- Java 21, Spring Boot 3.3.x, Spring Web, Spring Data JPA, Jakarta Validation, Actuator.
- Spring Security (active) + JJWT 0.12.6 — stateless JWT authentication.
- Lombok — used throughout (`@RequiredArgsConstructor`, `@Builder`, `@Getter`/`@Setter`).
- Database: H2 in-memory (default). PostgreSQL config present but commented.
- API base path: `/api` → e.g. `@RequestMapping("/clientes")` resolves to `/api/clientes`.
- OpenAPI 3 / Swagger UI at `/api/swagger-ui.html`.

---

## Architecture — Strict Layer Boundaries
```
controller → service → repository → model
                ↕
           dto / mapper
                ↕
        exception / config
```
Do not skip layers. Controllers do not access repositories. Mappers do not access repositories.

---

## DTO Rules
- All DTOs are Java `record`s.
- Always include `@JsonIgnoreProperties(ignoreUnknown = false)` — strict contract, reject unknown fields.
- Backend-computed fields (id, codigo, nomeCliente, statusPedido, dataPedido, valorTotal, descricaoProduto, precoUnitario, subtotal) **must** have:
  ```java
  @JsonProperty(access = JsonProperty.Access.READ_ONLY)
  @Schema(accessMode = Schema.AccessMode.READ_ONLY)
  ```
- Input fields use Jakarta Bean Validation: `@NotNull`, `@NotBlank`, `@Positive`, `@Size`, `@Max`, etc.
- **Price rule**: `precoUnitario` always comes from `Produto.preco` in the mapper. The client can never set a price.

---

## Mapper Rules
- Static `final` utility classes with private constructor. Never Spring beans.
- `toDTO(entity)` → API response.
- `toEntity(dto)` → new entity, must delegate to `updateEntity`.
- `updateEntity(entity, dto)` → updates **editable fields only** (e.g. `observacao`, `nome`, `descricao`).
- Business fields (status, total, code, dates, associations) are **set in the service**, not the mapper.

---

## Service Rules
- Class-level `@Transactional(readOnly = true)`. Write methods use `@Transactional`.
- `EntityNotFoundException` → entity not found or empty page/list.
- `EntityDuplicatedException` → duplicate business key (CPF, código de família, código de produto).
- `IllegalArgumentException` → invalid state or business rule violation.
- Business logic (status transitions, total calculation, code generation) lives here, not in controllers or mappers.

---

## Controller Rules
- Return `ResponseEntity<T>` always.
- `@Valid` on every `@RequestBody`.
- POST → `201 Created` + `Location` header.
- Paginated lists → `Pageable` + `@PageableDefault`.
- Document with `@Tag` (class), `@Operation` + `@ApiResponses` (method).

---

## Error Handling — XSS Safety Rule (Critical)
`GlobalExceptionHandler` must **never** echo `ex.getMessage()` for exceptions that may contain user input.

| Exception | Safe response message |
|---|---|
| `EntityNotFoundException` | `"Recurso não encontrado."` |
| `EntityDuplicatedException` | `"Registro duplicado."` |
| `IllegalArgumentException` | `"Operação inválida."` |
| `DataIntegrityViolationException` | `"Violação de integridade de dados."` |
| `Exception` (generic) | `"Erro interno. Tente novamente mais tarde."` |
| `MethodArgumentNotValidException` | Field + constraint message — **safe, include as-is** |
| `ConstraintViolationException` | Constraint message — **safe, include as-is** |
| `HttpMessageNotReadableException` | `"JSON mal formatado ou campo inválido."` |

`ErrorResponse` fields: `timestamp`, `status`, `error`, `message`, `path`.

---

## Order Flow Rules
- `criarPedido`: mapper sets only `observacao`; service sets `codigo`, `cliente`, `enderecoEntrega`, `statusPedido = PENDENTE`; `precoUnitario` sourced from `Produto.preco`.
- Status transitions enforced by `validarTransicaoStatus` — do not bypass.
- Allowed: `PENDENTE→CONFIRMADO|CANCELADO`, `CONFIRMADO→ENVIADO|CANCELADO`, `ENVIADO→ENTREGUE`. `ENTREGUE` and `CANCELADO` are terminal.
- Payment: one per order; `registrarPagamento` → order `CONFIRMADO`; `estornarPagamento` → order `CANCELADO`.

---

## Security and Auth
- `SecurityConfig` is active (stateless JWT). Bearer token in `Authorization` header.
- Public endpoints: `/auth/login`, `/auth/register`, `/swagger-ui/**`, `/v3/api-docs/**`, `/h2-console/**`. `DELETE /**` requires `ROLE_ADMIN`; all other endpoints require any authenticated user.
- `POST /auth/register` creates a `ROLE_USER` account (optionally linked to a `Cliente` via `clienteId`). Returns `TokenDTO`.
- `POST /auth/login` authenticates and returns `TokenDTO`.
- `ROLE_ADMIN` must be seeded directly in the database — there is no admin register endpoint.
- `JwtService` is a Spring `@Service` (reads `jwt.secret` and `jwt.expiration` from `application.properties`). Do not treat it as a static utility.
- `JwtAuthenticationFilter` is a Spring `@Component` in `config/`, not `service/`.
- `model/Usuario.java` implements `UserDetails`; `Role` enum has `ADMIN` and `USER`. Optional `@OneToOne` to `Cliente`.

---

## What NOT to Do
- Do not create `SwaggerConfig` — OpenAPI is configured in `OpenApiConfig` only.
- Do not add repository calls inside mappers.
- Do not set `precoUnitario` or `subtotal` from the request DTO.
- Do not call `setStatusPedido` directly without going through `validarTransicaoStatus` (except in order creation and payment flows).
- Do not reflect user-controlled data in error response messages.
- Do not make `JwtService` a static utility — it is a Spring `@Service`.
- Do not use `/auth/register` to create `ROLE_ADMIN` accounts — seed them directly in the database.

