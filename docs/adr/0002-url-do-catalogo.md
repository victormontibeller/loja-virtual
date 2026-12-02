# ADR 0002 — URL como estado navegável do catálogo

Data: 20/10/2026. Status: aceita. Origem: plano de navegação aprovado.

## Contexto

Filtros apenas na memória da página se perdem ao recarregar, compartilhar ou voltar pelo navegador. Consultas independentes podem terminar fora de ordem e mostrar um resultado que não corresponde à seleção.

## Decisão

Representar busca, família e página nos parâmetros `busca`, `familiaId` e `page` da rota `/`. Página começa em zero e muda para zero quando busca/família mudarem. Ler os parâmetros para carregar resultados e cancelar a consulta anterior quando eles forem alterados. Compartilhar a leitura de famílias entre consumidores.

Desde 01/12/2026 a seleção aceita também `modalidade`, `disponivel` e `sort` por nome. Busca, troca de família e refinamentos voltam à primeira página. O servidor aplica os filtros sobre a mesma variação ativa antes de paginar os produtos. As consultas usam `/familias` e `/produtos`.

## Consequências

Links tornam-se compartilháveis e o histórico restaura a seleção. Testes precisam cobrir recarga, voltar/avançar, valores inválidos tratados com segurança e respostas atrasadas. O estado local do formulário de busca não pode competir com a URL como fonte dos filtros aplicados.
