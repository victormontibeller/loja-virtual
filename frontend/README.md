# Loja 3D — frontend

Angular 21.2 / Node 24. Interface premium com azul, catálogo por famílias e jornadas de compra e atendimento. Backend em [`../backend`](../backend). Execute os comandos abaixo dentro de `frontend/`.

```sh
nvm use
npm ci
npm start
npm test -- --watch=false
npm run build
```

Desenvolvimento: http://localhost:4200; API: http://localhost:8080/api. Produção usa `/api` na mesma origem; servir o build com fallback SPA para `index.html`.

## Organização

- `src/app/layout/`: navegação de famílias, rodapé e estrutura compartilhada.
- `src/app/features/`: catálogo/produto, compra, conta, pedidos, administração e ajuda.
- `src/app/store/`: API, sessão, carrinho, modelos e cache público de famílias.
- `src/app/shared/`: cartões, ícones SVG locais, estilos de formulários e diálogos Material.
- `src/styles.scss`: tokens, base visual e classes compartilhadas. Seletores de campos, menus e tabelas ficam nos componentes.

Busca, família e paginação são representadas na URL. O frontend mantém o token JWT em sessionStorage, restrito pelo interceptor à origem e caminho da API. Retorno de pagamento consulta o servidor; não aprova o pedido.

## Testes de navegador

Inicie antes o `E2eApplication` do backend na porta 8082 com PostgreSQL exclusivo e administrador fictício. O procedimento está no [guia de testes](../docs/08_TESTES.md). Os testes recusam uma API sem `ambienteTeste=true`.

```sh
npx playwright install chromium
# Mesmo administrador fictício definido em ADMIN_EMAIL/ADMIN_PASSWORD da API:
export E2E_ADMIN_EMAIL='admin@example.test'
export E2E_ADMIN_PASSWORD='senha-ficticia-configurada-no-backend'
npm run e2e
```

`E2E_CHROME=1 npm run e2e` usa o Chrome já instalado. Playwright inicia o frontend na porta 4201 e verifica desktop/celular. `npm run e2e:serve` permite inspeção manual com o aviso de simulação; não iniciar outro servidor na mesma porta. Evidências de falhas ficam em `test-results/`; relatório em `playwright-report/`, ambos ignorados.

## Fontes de verdade

[Índice técnico](../docs/README.md) · [Design system](../docs/07_DESIGN_SYSTEM.md) · [Arquitetura](../docs/02_ARQUITETURA.md) · [Critérios de entrega](../docs/10_DEFINITION_OF_DONE.md).

O código anterior arquivado em `legacy/pre-loja-3d/` e o backup integral continuam preservados e fora do build. A migração atual removeu os módulos de tela substituídos de `store/`; serviços e contratos continuam compartilhados. Nenhuma credencial de provedor deve entrar no Angular.
