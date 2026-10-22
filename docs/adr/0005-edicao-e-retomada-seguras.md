# ADR 0005 — Versões de edição e retomada de compra

Data: 20/10/2026. Status: aceita. Origem: achados A01 e A02 da auditoria do projeto.

## Contexto

Um formulário administrativo aberto antes de uma venda poderia restaurar o estoque antigo. Na compra, a chave idempotente salva sem uma retomada independente dos campos da tela podia ser abandonada após recarga, criando outro pedido.

## Decisão

Manter as versões otimistas do produto e dos SKUs no contrato de leitura e edição. A API exige a versão recebida na leitura para atualizar registros existentes, conserva os locks de estoque e executa flush antes de devolver as novas versões. Ausência de versão é erro de entrada; divergência é conflito e exige recarregar. Não substituir automaticamente a versão do formulário nem mesclar seu estoque com dados mais recentes.

No navegador, persistir antes do envio a identidade do comprador, o comando completo (IDs e quantidades) e a chave idempotente em `sessionStorage`. A retomada reenvia esse comando sem depender da cotação ou do carrinho atuais. Resultado incerto bloqueia nova tentativa; sucesso ou recusa comprovadamente anterior à reserva libera o registro. A API continua sendo a autoridade de propriedade, preços, reserva e idempotência.

O formato anterior sem comprador só pode ser vinculado após comprovação da propriedade do endereço pela API. Sem prova, preservar o registro e orientar a consulta dos pedidos na conta de origem.

## Consequências

DTOs, OpenAPI, Insomnia e tipos Angular evoluem juntos. Testes PostgreSQL cobrem edição/venda concorrentes e repetição com cotação expirada; testes Angular e Playwright cobrem recarga após perda da resposta, troca de conta e respostas atrasadas. O escopo da persistência é a aba/sessão do navegador; fechar a sessão ou trocar de dispositivo exige consultar Meus pedidos. Não se promete recuperação entre dispositivos nem se confirma pagamento pelo navegador.
