# GitHub Copilot — Loja 3D

Responda sempre em PT-BR. Leia e siga [AGENTS.md](../AGENTS.md); preserve alterações preexistentes e não publique automaticamente.

A fonte de verdade está no [índice normativo](../docs/README.md). Consulte especialmente [arquitetura](../docs/02_ARQUITETURA.md), [engenharia](../docs/03_ENGENHARIA.md), [segurança](../docs/04_SEGURANCA.md), [banco e concorrência](../docs/05_BANCO_E_CONCORRENCIA.md), [API](../docs/06_API.md), [design system](../docs/07_DESIGN_SYSTEM.md) e [critérios de conclusão](../docs/10_DEFINITION_OF_DONE.md).

O monorepo organiza a aplicação em `backend/`, `frontend/` e `docs/`. Execute Maven/Compose a partir de `backend/` e npm a partir de `frontend/`.

Este projeto usa Java 21, Spring Boot 4.1.1, Spring Security 7, Jackson 3, PostgreSQL 18/Flyway/Hibernate validate e Angular 21.2/Node 24. Instruções antigas de H2, `clienteId` no cadastro, preço no mapper, registro local de aprovação/estorno e CRUD público de clientes não se aplicam.

Relatórios em [histórico](../docs/historico/README.md) descrevem apenas a versão e o ambiente registrados. Não reativar contratos antigos ou consumidores em `frontend/legacy/`. Atualizar contratos e consumidores juntos; informar testes efetivamente executados e homologações pendentes.
