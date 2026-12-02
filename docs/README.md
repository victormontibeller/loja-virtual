# Documentação da Loja 3D

Esta é a documentação normativa da aplicação atual. O código, os contratos gerados e os comandos abaixo devem evoluir juntos. Um documento de auditoria comprova somente a versão e o ambiente que registra; não substitui estas regras nem comprova o estado atual.

| Documento | Responsabilidade |
| --- | --- |
| [Produto](01_PRODUTO.md) | Público, jornadas, regras comerciais e limites da versão |
| [Arquitetura](02_ARQUITETURA.md) | Camadas, componentes e fluxos críticos |
| [Engenharia](03_ENGENHARIA.md) | Organização, contratos, manutenção e remoção de código |
| [Segurança](04_SEGURANCA.md) | Autorização, dados pessoais, credenciais e pagamentos |
| [Banco e concorrência](05_BANCO_E_CONCORRENCIA.md) | Flyway, invariantes, locks e idempotência |
| [API](06_API.md) | Interfaces, erros, paginação e atualização dos consumidores |
| [Design system](07_DESIGN_SYSTEM.md) | Identidade, navegação, componentes e acessibilidade |
| [Testes](08_TESTES.md) | Comandos reproduzíveis e matriz de cenários |
| [Operação](09_OPERACAO.md) | Ambientes, configuração, diagnóstico e preparação para Linux/Hermes |
| [Critérios de conclusão](10_DEFINITION_OF_DONE.md) | Evidências exigidas para uma entrega |
| [Homologação externa](homologacao.md) | Aceite Mercado Pago e Correios, ainda pendente |
| [Decisões arquiteturais](adr/README.md) | Contexto, decisão e consequências |
| [Histórico e evidências](historico/README.md) | Auditorias datadas e limitações das validações anteriores |

A estrutura se inspira na separação entre regras, decisões e evidências do projeto schools. Regras de Django, multitenancy, reset de banco e ferramentas daquele projeto não se aplicam à Loja 3D.

Ao alterar comportamento, atualizar o documento responsável e, quando necessário, um ADR. Não manter cópias conflitantes de comandos no README, em instruções para agentes ou em relatórios históricos. Arquivos históricos permanecem acessíveis nos caminhos originais.

O repositório reúne `backend/`, `frontend/` e `docs/`. Os caminhos de arquivos nesta documentação partem da raiz do repositório, salvo quando o comando indica outro diretório. Maven, Compose e `.env` pertencem a `backend/`; npm e Playwright, a `frontend/`. O [ADR 0006](adr/0006-monorepo.md) registra a reorganização e os caminhos anteriores. Comandos e evidências dos relatos históricos descrevem a estrutura existente na data de sua execução.

A [entrega de compra e divulgação de 01/12/2026](historico/2026-12-01-compra-e-divulgacao.md) registra a validação das variações, do compartilhamento, do frete por CEP e do checkout.

A [auditoria anterior](historico/2026-10-20-auditoria-projeto.md) registra as reproduções que motivaram as correções. O [design system](historico/2026-10-20-design-system.md) e seus resultados anteriores permanecem no histórico; regras atuais e evidências de cada versão são documentos distintos.
