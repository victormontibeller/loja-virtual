# AGENTS.md — Loja 3D

Responda sempre em PT-BR. Preserve alterações preexistentes e não publique automaticamente.

## Execução e arquitetura

- Java 21, Spring Boot 4.1.1, Spring Security 7, Jackson 3 (`tools.jackson`), JJWT 0.12.6, springdoc 3.1.1.
- PostgreSQL 18 em todos os perfis; Flyway versiona o esquema e Hibernate usa `validate`. Não use H2 para aceite, `ddl-auto=update/create`, `baseline-on-migrate` ou reset automático.
- Monorepo: backend Java em `backend/`, Angular 21.2/Node 24 em `frontend/` e documentação canônica em `docs/`. API sob `/api`.
- Controller → service → repository → entity. Records de entrada e saída separados; mapper estático sem acesso a repositórios.
- Serviços transacionais com leituras `readOnly=true`; chamadas HTTP aos provedores ficam fora das transações. Orquestradores usam serviços de transação separados.
- Execute Maven a partir de `backend/`: `./mvnw test` precisa de PostgreSQL exclusivo, configurado com `TEST_DB_URL/USERNAME/PASSWORD`. `./mvnw clean package` gera o JAR.

## Contratos e acesso

- Entrada: `@Valid`, rejeição de campos desconhecidos, validação de elementos nulos. Saída: campos calculados somente leitura. Não aceitar preço, saldo reservado, total, role ou status vindos do comprador.
- Cadastro cria usuário e cliente próprio com email normalizado. Nunca reintroduzir associação pública por `clienteId`.
- Catálogo público somente ativo; `/me/**` aplica propriedade no serviço. `/admin/**` exige ADMIN no filtro e no serviço.
- Bearer JWT; frontend guarda token em sessionStorage e só o envia à origem e caminho da API. Admin somente por bootstrap de ambiente.
- Listas vazias retornam 200. Paginação `{content, number, size, totalElements, totalPages}`. Erros `{timestamp,status,error,code,message,path}`, incluindo 401/403. Nunca refletir mensagens externas, SQL ou entrada arbitrária.
- CPF e telefone exigidos antes da reserva do checkout. Atualizar perfil não substitui/apaga endereços. IDs de criação e campos de pagamento não são editáveis.
- Persistir CPF validado como 11 dígitos; não contornar colisões/invalidade detectadas pela V5. Senhas têm limite de 72 bytes UTF-8 antes do BCrypt, sem truncamento.
- Edição administrativa exige versões do produto/SKUs recebidas na leitura. Conflito exige recarga; nunca reenviar saldo antigo com uma versão substituída automaticamente.

## Estoque e atendimento

- SKU tem modalidade imutável `PRONTA_ENTREGA` ou `ENCOMENDA`; indisponibilidade não converte uma na outra.
- Travar cliente para idempotência e alterações de endereço; travar pedido antes dos SKUs no atendimento. Travar SKUs em ordem crescente. Transações financeiras travam tentativa → pedido → SKUs.
- Pronta entrega: saldo físico, reservado e baixa na confirmação. Encomenda: unidades pendentes limitadas; reserva no checkout, produção após pagamento; liberação ao concluir/cancelar.
- Pedido armazena snapshots. Pagamento, produção e entrega são estados separados. Não expedir sem pagamento aprovado e produção concluída/dispensada.
- Reserva inicial configurável por `RESERVA_MINUTOS` (padrão 30, intervalo 1–60) e cotação de 15 minutos. UI usa `reservaAtiva`/`expiraEm`. Liberação idempotente. Pagamento tardio recupera todos os itens atomicamente ou entra em REVISAO para reembolso administrativo.
- Checkout no navegador persiste comprador, comando e chave antes do envio; resultado incerto exige retomar a mesma tentativa, sem apagar ao recalcular/sair. Ver [ADR 0005](docs/adr/0005-edicao-e-retomada-seguras.md).
- Não confirmar pagamentos pelo retorno do navegador nem pelos dados crus do webhook. Validar assinatura e consultar Orders, conferindo referência, recebedor, moeda, valor e ambiente.
- Provedores `PagamentoGateway` e `FreteGateway` são substituíveis. Sem configuração: 503 explícito; nunca inventar preço/prazo/aprovação na aplicação normal.
- Jobs usam tentativas/eventos persistidos. Reembolso integral antes de envio, confirmado consultando o provedor. Não reintroduzir aprovação/estorno exclusivamente locais.

## Testes e evidências

- Manter regressões de propriedade, preço, endereço, nulidade, estado terminal e concorrência PostgreSQL.
- `E2eApplication` fica exclusivamente em `backend/src/test`; provedores fictícios nunca entram no JAR. Frontend E2E exibe aviso de simulação.
- Alterar DTOs, OpenAPI, Insomnia e tipos Angular juntos. Documentar limitação/homologação externa pendente sem afirmar validação que não ocorreu.
- Frontend antigo foi preservado em `frontend/legacy/` e backup; não reativar consumidores dos contratos anteriores.

## Documentação canônica

- [Índice normativo](docs/README.md): produto, arquitetura, engenharia, segurança, banco/concorrência e API.
- Interface: [design system](docs/07_DESIGN_SYSTEM.md) e [decisões arquiteturais](docs/adr/README.md).
- Entrega: [testes](docs/08_TESTES.md), [operação e configuração](docs/09_OPERACAO.md) e [critérios de conclusão](docs/10_DEFINITION_OF_DONE.md).
- Relatos de auditoria e validação são [históricos](docs/historico/README.md), não comprovação do estado atual. Homologação externa segue [roteiro próprio](docs/homologacao.md).
