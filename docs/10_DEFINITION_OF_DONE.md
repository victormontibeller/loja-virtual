# Critérios de conclusão

Uma entrega informa claramente quais critérios foram atendidos, não aplicáveis ou continuam pendentes. “Build passou” não encerra validações de autorização, negócio, layout ou homologação.

## Código e contratos

- [ ] Alterações preexistentes foram identificadas e preservadas.
- [ ] Triagem da área afetada cobre segurança, integridade e desempenho.
- [ ] Regras permanecem em services e HTTP externo fora das transações.
- [ ] Código substituído saiu dos consumidores ativos; remoções e fallback preservado foram explicitados.
- [ ] `frontend/legacy/` e backups não foram reativados nem descartados.
- [ ] Se houve mudança de API: DTOs, OpenAPI, Insomnia, tipos Angular e consumidores foram atualizados juntos.
- [ ] Se houve mudança de esquema: migration versionada revisada e aplicada em PostgreSQL exclusivo, sem reset ou baseline.

## Comportamento e interface

- [ ] Regra alterada tem evidência reproduzível e regressão focada quando envolver risco.
- [ ] Propriedade, role, preço, reservas, estados terminais e idempotência continuam protegidos.
- [ ] Catálogo restaura busca, família, modalidade, disponibilidade, ordenação e página pela URL e rejeita efeitos de respostas antigas.
- [ ] Carregamento, vazio, erro, indisponibilidade e dados ausentes têm apresentação utilizável.
- [ ] Cabeçalho, lateral de 240 px e painel abaixo de 1024 px seguem o design system.
- [ ] Desktop, tablet, 390 × 844 e zoom de 200% foram inspecionados sem overflow da página.
- [ ] Teclado, foco, contraste, títulos de página e painel móvel foram verificados.
- [ ] Checkout preserva cálculo oficial, confirmação e tratamento de cotação expirada.

## Verificação

- [ ] Em `backend/`, `./mvnw test` executado com PostgreSQL exclusivo e resultado registrado.
- [ ] Em `backend/`, `./mvnw clean package` executado; fixture não consta do JAR.
- [ ] Em `frontend/`, `npm test -- --watch=false` e `npm run build` executados com Node 24.
- [ ] Em `frontend/`, `npm run e2e` executado para mudanças relevantes de interface.
- [ ] Integração API/PostgreSQL e navegador controlado verificados quando o fluxo exige.
- [ ] Resultados distinguem mock, fixture integrada e contas externas.
- [ ] Logs, capturas e relatórios não contêm segredos ou dados pessoais reais.

## Documentação e entrega

- [ ] Documentos canônicos e ADRs correspondem ao comportamento implementado.
- [ ] Links e comandos foram conferidos; caminhos temporários não aparecem como configuração durável.
- [ ] Evidência registra data, base/diff, runtime, banco, cenários, resultado e limitações.
- [ ] Pendências externas Mercado Pago/Correios, Docker e Linux/Hermes são explícitas.
- [ ] Nenhuma publicação, commit ou envio externo foi executado sem autorização.

O histórico existente não preenche automaticamente estes itens. Para iniciar testes e registrar evidência, seguir [Testes](08_TESTES.md); para produção, seguir [Operação](09_OPERACAO.md).
