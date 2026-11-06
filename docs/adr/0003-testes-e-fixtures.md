# ADR 0003 — PostgreSQL e simulação isolada nos testes

Data: 20/10/2026. Status: aceita. Origem: regras atuais de integridade e plano de validação de interface.

## Contexto

Estoque, capacidade e pagamentos dependem de constraints, locks e concorrência reais. Testar somente mocks ou banco com semântica diferente não demonstra esses comportamentos. Testes de navegador precisam ser reproduzíveis sem criar cobranças.

## Decisão

Executar integração e concorrência em PostgreSQL 18 exclusivo. Manter testes Angular para lógica de interface, Playwright para interação real de navegador e a fixture `E2eApplication` exclusivamente em `backend/src/test` para API/PostgreSQL com provedores controlados.

O frontend E2E exibe aviso persistente de simulação. Provedores fictícios não entram no JAR. Homologação das contas Mercado Pago/Correios é uma verificação separada, com credenciais e aceite próprios.

## Consequências

As suítes locais não dependem de cobranças externas, mas não autorizam declarar integração contratual homologada. Documentar qual camada foi exercitada e verificar o JAR. Não usar H2, reset automático ou banco real de compradores para facilitar testes.
