# Auditoria frontend — 2026-10-20

## P1/P2 — chave de idempotência perdida ao recriar checkout

Fonte: `src/app/features/checkout/checkout.ts:317-342` e `382`.
A tentativa é salva em sessionStorage mas a tela não reconstitui endereço/cotação/seleção. Após erro de resposta (HTTP 503 ou perda de conexão) e voltar/recarregar a tela, tentativaAnterior() passa a null e não existe fluxo de recuperação. Calcular frete novamente apaga a chave, a compra seguinte envia outra chave para os mesmos itens e endereço. Se a primeira requisição foi confirmada pelo servidor, há risco de nova reserva/pedido duplicados. O backend só reconhece cliente + chave + conteúdo, portanto a mudança de chave contorna sua deduplicação intencionalmente limitada.

Reprodução isolada executada: `/private/tmp/loja3d-audit-frontend/src/app/features/checkout/checkout.spec.ts` teste AUDITORIA. Com HttpTestingController, 6 testes existentes + 1 reprodução = 7 aprovados. Log `/private/tmp/loja3d-audit-checkout.log`. Prova de comportamento frontend; não cria duplicados reais no PostgreSQL.

Correção sugerida: armazenar tentativa por cliente com corpo integral e chave e oferecer recuperação independente do estado atual de cotação; não descartar tentativa de resultado desconhecido em cotar/alterar sem conciliar ou tornar o abandono explícito. Validar recarga e saída/retorno da rota, além de repetição na mesma instância.

## P2 — Cancelar diálogo durante gravação não cancela operação nem atualiza lista

Fonte: `src/app/features/catalogo/produtos/produto-form-dialog.component.ts:123-127,220-229`; consumidor `src/app/features/admin/admin.ts:238-241`.
Cancelar continua habilitado e MatDialog.disableClose é false durante PUT/POST. O fechamento emite undefined; request continua. Ao confirmar depois, ref.close(true) já não emite outro resultado. Admin só recarrega se afterClosed emite truthy. Resultado: produto foi gravado apesar do cancelamento visual, lista permanece desatualizada e pode induzir outra edição com valores anteriores.

Reprodução isolada executada com MatDialog real + HttpTestingController: `/private/tmp/loja3d-audit-frontend/src/app/features/admin/admin.audit.spec.ts`; 1 teste aprovado confirmando afterClosed=[undefined], req.cancelled=false e ausência de notificação tardia. Log `/private/tmp/loja3d-audit-admin.log`.

Correção sugerida: impedir Cancelar/Escape/backdrop durante gravação, informar operação em andamento e liberar fechamento após falha; ou modelar confirmação e resultado de operação independentemente do ciclo do diálogo.

## P3 — ajuda aponta prazo de reserva ausente na página do pedido

`src/app/features/ajuda/ajuda.ts:60-61` diz conferir prazo exibido no pedido. `Pedido.expiraEm` existe em models.ts, mas Pedidos não usa o campo em seu template. A confirmação/continuação do pagamento não mostra quando a reserva termina. Corrigir interface com expiraEm contextual ao estado ou retirar promessa de exibição; preferir exibir informação relevante ao comprador.

## Obsoleto removido

`src/environments/environment.prod.ts`: duplicata sem importação, referência de CLI, E2E ou docs. Production em angular.json usa environment.production.ts. Exclusão executada no frontend original; backup `/private/tmp/loja3d-audit-environment.prod.ts`, SHA256 `45e40368375c3eecac3231a677bd5614f9dba9b22638b0490ab0f516c2a900a0`.
Após remoção, os 24 arquivos TypeScript não teste em src foram verificados por grafo de imports estáticos/dinâmicos; todos são alcançados ou são entradas main/replacements. Não foram removidos serviços compartilhados, diálogos ativos, fontes de legacy ou artefatos históricos.

## Observações verificadas

JWT segue em sessionStorage e interceptor verifica origem e limite de path; sem innerHTML/eval/bypassSecurityTrust nas fontes atuais. Guards e separação 403/404 presentes. Catálogo/produto cancelam leituras anteriores; famílias reutilizadas por CatalogoState; UI compartilhada de forms/icon/card/dialog e tokens presentes. Rotas são lazy. São constatações do escopo frontend, não auditoria completa de XSS/segurança do servidor.

Nenhum código funcional alterado além da exclusão comprovadamente morta. Testes de reprodução ficaram na cópia temporária, não nas suítes normais (eles assertam o comportamento defeituoso). Não executei E2E porque API 8082 estava indisponível; não alterei banco nem fixtures.
