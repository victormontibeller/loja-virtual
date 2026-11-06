# Loja 3D — frontend

Responda em PT-BR, preserve alterações existentes e não publique automaticamente.

As regras do produto e da API estão em [../AGENTS.md](../AGENTS.md). Consulte o [índice técnico](../docs/README.md), o [design system](../docs/07_DESIGN_SYSTEM.md) e os [critérios de entrega](../docs/10_DEFINITION_OF_DONE.md).

- Angular 21.2, Node 24 e dependências pelo lockfile. Telas em `features/`; serviços/modelos compartilhados em `store/`; componentes em `shared/` e navegação em `layout/`.
- Tokens em `src/styles.scss`; estilos de formulário compartilhados são incluídos no escopo de cada componente. Evite seletores globais de header, nav, aside, input e button.
- Famílias públicas vêm de `CatalogoState`; filtros de catálogo ficam na URL. Cancele consultas anteriores ao alterar filtros/slug.
- Preserve foco, nomes acessíveis, estados vazios/erro/carregamento, teclado, painel móvel e redução de movimento.
- JWT em sessionStorage, enviado somente à API própria. Preço, disponibilidade, totais e confirmação de pagamento são do backend. Nunca confirmar pagamento por parâmetros do navegador.
- Confirme regressões com `npm test -- --watch=false`, `npm run build` e `npm run e2e` conforme o guia. E2E só aceita a API com `ambienteTeste=true`, na porta 8082, e administrador fictício por ambiente.
- Não reative `legacy/`, não altere contratos isoladamente e não inclua segredos ou imagens fictícias de produtos na aplicação normal.
