# Design system e documentação — 20/10/2026

Implementação local concluída, sem commit, push ou deploy. Backend baseado em `05a31b4` com alterações extensas preexistentes, preservadas. Frontend na pasta irmã `loja-virtual-web`, que já não tinha repositório Git próprio. Não foram alterados contratos REST, migrations ou regras de negócio do backend nesta entrega.

## Entrega

- Interface premium com azul, marca à esquerda, busca e ações de conta/suporte/carrinho à direita; lateral de famílias de 240 px no catálogo e produto, painel móvel abaixo de 1024 px e navegação própria para administração.
- Catálogo com URL compartilhável, cancelamento de consultas anteriores, leitura compartilhada das famílias, paginação e estados de carregamento/erro/vazio. Produto com título dinâmico, galeria sem cortes, opções, disponibilidade e preço variável.
- Checkout em quatro blocos, resumo aderente no desktop, tratamento da cotação expirada e recuperação da mesma tentativa após perda de resposta. Mantidos cálculos oficiais e chave de idempotência. Conta retorna à compra após autenticação por destino interno permitido.
- Conta, pedidos e administração com estilos consistentes e componentes compartilhados. Estados financeiros, de produção e de entrega separados. Edição de produto fica bloqueada durante a atualização da lista para evitar reabrir dados antigos.
- Central de ajuda, página inexistente distinta de acesso negado, foco em navegação, labels dos ícones, ciclo de Tab/Escape e skip link verificados.
- Dez documentos normativos, índice, quatro ADRs, histórico separado e instruções de agentes atualizadas. Instruções Copilot antigas de H2, associação pública por clienteId e pagamento local foram removidas.

## Verificação executada

| Verificação | Resultado |
| --- | --- |
| Baseline Angular antes das alterações | 4 testes passaram |
| `./mvnw clean package`, Java 21.0.9, PostgreSQL 18.4 | 26 testes passaram; JAR gerado |
| Conteúdo do JAR | Sem E2eApplication ou Fixture de teste |
| `npm ci`, Node 24.21.0 | Lockfile instalado; npm reportou 0 vulnerabilidades |
| `npm test -- --watch=false` no frontend original | 26 testes passaram |
| `NG_BUILD_MAX_WORKERS=2 npm run build` no frontend original | Concluído sem avisos de orçamento; inicial 404,20 kB, transferência estimada 109,01 kB |
| `E2E_CHROME=1 npm run e2e`, administrador fictício por ambiente | 18 testes passaram em desktop e celular |
| Markdown e consumidores removidos | Links locais conferidos; sem imports das telas antigas; `git diff --check` passou |

A suíte de navegador usa a API real da aplicação com PostgreSQL exclusivo e provedores de pagamento/frete fictícios. Cobre filtros/histórico, vazio, títulos, imagem ausente, teclado, foco, drawer, skip link, carrinho, cadastro, perfil, endereço, compra mista, aprovação por conciliação, proibição de administração ao comprador, edição persistida do catálogo, produção, expedição e reembolso integral por diálogo. Produtos exclusivos da suíte são desativados ao concluir, preservando seu estoque atual e histórico; o banco não é truncado.

O teste de expiração distingue uma nova compra de recuperar uma tentativa já enviada: a mesma chave e o mesmo corpo podem consultar a operação após expirar a cotação; o servidor continua decidindo o resultado. Também há regressões de respostas de frete obsoletas, cliques duplicados, navegação entre pedidos e recusa de retorno externo após login.

Desktop 1440 × 1000 e celular 390 × 844 foram inspecionados. Foram verificados também 768 × 1024, 1280 × 600 e reflow de 640 × 450, equivalente à área útil de 1280 × 900 a 200%. O controle nativo de zoom do navegador **não foi aferido separadamente**. Os testes verificam ausência de overflow da página; tabelas administrativas mantêm rolagem local.

Contraste medido: azul/branco 6,37:1; texto secundário/fundo claro 5,06:1; grafite/branco 15,01:1; badge 7,72:1; erro 7,57:1. Isso verifica as combinações principais, não constitui auditoria WCAG integral.

## Evidências e reprodução

[Resultados estruturados](../evidencias/design-system-2026-10-20/resultados.json) · [Manifesto de alterações do frontend](../evidencias/design-system-2026-10-20/arquivos-frontend.json) · [Testes Angular](../evidencias/design-system-2026-10-20/frontend.txt) · [Build](../evidencias/design-system-2026-10-20/build.txt) · [Playwright](../evidencias/design-system-2026-10-20/e2e.txt).

| Tela | Desktop | Celular |
| --- | --- | --- |
| Vitrine | [Captura](../evidencias/design-system-2026-10-20/vitrine-desktop.png) | [Captura](../evidencias/design-system-2026-10-20/vitrine-mobile.png) |
| Produto | [Captura](../evidencias/design-system-2026-10-20/produto-desktop.png) | [Captura](../evidencias/design-system-2026-10-20/produto-mobile.png) |
| Checkout | [Captura](../evidencias/design-system-2026-10-20/checkout-desktop.png) | [Captura](../evidencias/design-system-2026-10-20/checkout-mobile.png) |
| Reembolso | [Captura](../evidencias/design-system-2026-10-20/reembolso-desktop.png) | [Captura](../evidencias/design-system-2026-10-20/reembolso-mobile.png) |

Seguir [08_TESTES](../08_TESTES.md). Nesta execução, o PostgreSQL de teste usou porta 15435, bancos `loja_design_test` e `loja_design_e2e`, em `/private/tmp/loja3d-pg-design`, sem utilizar o banco normal da loja. API de fixture em 8082 e frontend em 4201. Esse ambiente temporário não é persistência de produção; disponibilidade dos processos depende desta sessão.

## Remoções e preservação

Removidos do frontend ativo os módulos substituídos `store/catalogo.ts`, `store/checkout.ts`, `store/conta.ts`, `store/pedidos.ts` e `store/admin.ts`; as rotas agora carregam `features/`. Mantidos `store/api.ts` e `store/models.ts`, o carrinho/sessão e os diálogos Material. Removidos o favicon antigo sem consumidor e os links de fontes Google/Material Icons; fonte de sistema e SVG locais atendem a interface.

`legacy/` e seu backup integral continuam intactos. Antes da aplicação, os arquivos originais substituídos foram guardados em `var/frontend-before-design-system-20261020.tar.gz` no backend (arquivo local ignorado). A aplicação verificou hashes para não sobrescrever edições concorrentes; o manifesto registra os arquivos finais. Não houve descarte/reset das alterações de Java, dados ou configuração preexistentes.

## Pendências reais

- Mercado Pago e Correios continuam sem homologação externa; nenhum pagamento real foi realizado.
- Docker/Compose, Linux/Hermes, publicação e infraestrutura de produção não foram executados.
- Produtos sem imagem cadastrada exibem placeholder neutro; não foram inventadas fotos, avaliações ou condições comerciais.
- A central de ajuda não anuncia contato ou prazo de atendimento ainda não configurado.
- A medição de reflow e contraste acima não substitui uma auditoria completa com tecnologias assistivas e zoom nativo.
