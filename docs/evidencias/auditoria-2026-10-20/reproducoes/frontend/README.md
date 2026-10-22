# Reprodução isolada — frontend

Estes probes confirmam comportamento defeituoso do código auditado. Não são testes de regressão com comportamento esperado e não devem entrar na suíte normal.

1. Copie `src/`, `angular.json`, `tsconfig*.json` e `package.json` do frontend para um diretório temporário novo. Disponibilize o `node_modules` instalado com o lock do projeto por cópia ou symlink; use Node 24.
2. Nesse diretório temporário, aplique `patch -p1 < /caminho/checkout-probe.patch`.
3. Copie `admin.audit.spec.ts` para `src/app/features/admin/admin.audit.spec.ts` dessa cópia.
4. Execute `npm test -- --watch=false --include=src/app/features/checkout/checkout.spec.ts` e `npm test -- --watch=false --include=src/app/features/admin/admin.audit.spec.ts`.

Resultado auditado: checkout 7/7 (6 existentes + 1 probe); admin 1/1. Ambos usam HttpTestingController, sem acessar API nem banco. O probe checkout simula resposta de erro após tentativa, recria o componente mantendo armazenamento, constata ausência de recuperação e chave nova após recotação. O probe admin usa MatDialog real, fecha durante PUT pendente e constata que a resposta tardia não altera o resultado de fechamento.

A correção futura deve inverter as assertivas de defeito e converter cenários pertinentes em regressões permanentes.
