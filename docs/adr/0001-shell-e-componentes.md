# ADR 0001 — Shell responsivo e componentes compartilhados

Data: 20/10/2026. Status: aceita. Origem: plano de design system aprovado.

## Contexto

A loja precisa tornar busca, famílias e ações de compra previsíveis em todas as telas. Estilos globais genéricos e páginas concentradas em `store/` dificultam manter consistência sem afetar menus, checkout e formulários.

## Decisão

Adotar identidade premium com azul `#2359c4`, tokens comuns e componentes visuais compartilhados. Preservar Angular Material/CDK nos controles já existentes. Cabeçalho horizontal reúne marca, busca e conta/suporte/carrinho. Famílias ocupam lateral de 240 px na vitrine e produto a partir de 1024 px; abaixo disso, painel sobreposto acessível. Conta/compra usam conteúdo amplo, administração tem navegação própria. A entrada da gestão oferece pendências de produção, expedição e análise, com acesso direto ao catálogo e estoque.

Organizar páginas em `features/`; manter serviços e modelos compartilhados em `store/`. Extrair cada página junto à sua migração e remover somente consumidores efetivamente substituídos. Regras financeiras continuam na API.

## Consequências

O shell e os componentes recebem testes de teclado/foco e inspeção responsiva. O layout tem identidade única sem trocar toda a biblioteca de controles. A lateral não deve ser replicada por página. O arquivo histórico `frontend/legacy/` continua preservado e fora do build.
