# Banco e concorrência

## Esquema

PostgreSQL 18 em todos os perfis. `spring.jpa.hibernate.ddl-auto=validate`, Flyway habilitado e limpeza desabilitada. Não usar H2 para aceite, `ddl-auto=update/create`, `baseline-on-migrate` ou reset automático.

As migrations em `backend/src/main/resources/db/migration` são a fonte do esquema:

| Versão | Alteração |
| --- | --- |
| V1 | Modelo Loja 3D, índices, referências e constraints |
| V2 | Ampliação da descrição de snapshot do item para 600 caracteres |
| V3 | Chave persistida de reembolso |
| V4 | Versão otimista do produto para impedir edições obsoletas |
| V5 | CPF canônico com validação prévia, proteção de formato e unicidade existente preservada |
| V6 | Recuperação de senha, versão das sessões e fila de email |
| V7 | Galeria ordenada do SKU e dimensões opcionais da peça em centímetros |

O esquema antigo do CRUD não é convertido automaticamente. Preservar o banco anterior; uma instalação inicial da Loja 3D usa banco vazio dedicado. Em instalações Loja 3D existentes, aplicar as novas versões Flyway sem descartar dados.

## Invariantes

- SKU: `estoque >= 0`, `0 <= reservado <= estoque`, `0 <= pendentes <= limite_pendentes` e preço positivo.
- A galeria no SKU contém até oito caminhos de mídia e preserva a ordem. As três medidas da peça devem estar ausentes ou todas presentes e positivas. A V7 mantém as medidas de embalagem existentes.
- Pedido: `total = subtotal + frete`, valores não negativos e snapshots estáveis.
- Item: quantidade e preço unitário positivos.
- Checkout: unicidade de cliente/chave, uma tentativa por pedido e referência externa única.
- Cliente: CPF opcional, armazenado como 11 dígitos e único entre todas as contas, inclusive em atualizações concorrentes.
- Eventos: chave única para deduplicação. Histórico registra as transições de atendimento.

As constraints são defesa adicional às validações dos services. `@Version` existe em produto, SKU, pedido e tentativa; operações agregadas continuam exigindo locks. A edição administrativa exige as versões de produto e SKUs recebidas na leitura; ajuste de estoque exige a versão do SKU. Versão ausente/inválida retorna 400; versão ultrapassada retorna 409 `EDICAO_DESATUALIZADA`. Concorrência detectada no flush também retorna 409 `CONFLITO`. Recarregar antes de editar novamente; nunca repetir automaticamente com versões novas e os valores antigos.

## Ordem dos locks

| Operação | Ordem e motivo |
| --- | --- |
| Checkout e endereços | Cliente antes de validar idempotência ou editar endereço |
| Reserva de vários itens | SKUs em ordem crescente de ID |
| Atendimento/cancelamento/expiração | Pedido antes dos SKUs |
| Confirmação e reembolso | Tentativa → pedido → SKUs em ordem crescente |

Manter essa ordem em todas as novas operações; inverter a ordem aumenta o risco de deadlock. Não manter locks durante HTTP externo. Depois da consulta de frete, validar de novo o contexto dentro da transação.

## Reservas e concorrência

Pronta entrega reserva unidades no checkout e baixa o saldo físico na aprovação. Encomenda ocupa capacidade pendente no checkout; só produz após pagamento e libera capacidade ao concluir/cancelar. As rotinas de liberação precisam ser idempotentes.

Cotação dura 15 minutos. A reserva inicial usa `RESERVA_MINUTOS`, padrão 30 e intervalo 1–60. Repetir checkout não renova sua validade. Em confirmação tardia, recuperar todos os itens na mesma transação; falha em qualquer item exige revisão, sem recuperação parcial.

A assinatura do pedido inclui conteúdo da compra; reutilizar chave com outro conteúdo gera 409. Tentativa persistida e lease permitem retomar timeout de criação sem duplicar compra. Pedido enviado/entregue e pagamento estornado não podem ser regredidos por repetição ou evento atrasado.

## Ambientes e proteção

Dev, testes unitários/integrados e navegador controlado usam bancos separados. `TEST_DB_URL` nunca aponta para dev compartilhado ou produção. O script local cria apenas `loja_3d_dev`; o operador cria os bancos de teste necessários. Ele não apaga nem reinicializa um cluster existente.

Backups incluem dump lógico do PostgreSQL e mídia; validar restauração em uma instância separada antes da publicação. A instância local atual é compartilhada com Schools em `127.0.0.1:5432`, mantendo bancos separados. O cluster anterior em `backend/var/postgres-local` é preservado, dentro da pasta sincronizada: não copiar/sincronizar arquivos físicos de um cluster em execução. Para persistência durável, usar instância fora dessa pasta. Caminhos temporários de auditorias antigas não são configuração atual.

## Migração de documentos existentes (V5)

A V5 trava a escrita de clientes, verifica formatos, dígitos verificadores e colisões após remoção de máscara **antes** de modificar qualquer linha. Só depois normaliza documentos válidos, converte documentos vazios em `null` e adiciona o `CHECK` de 11 dígitos. A unicidade definida na V1 permanece. A migração é transacional no PostgreSQL.

Se houver documento inválido ou colisão, a migração falha com `CPF_MIGRACAO_INVALIDO` ou `CPF_MIGRACAO_COLISAO`, sem imprimir documentos ou IDs. Nenhum cliente é apagado/mesclado e nenhuma normalização parcial é persistida. O operador deve resolver os registros por procedimento administrativo autorizado, após backup, e reaplicar a migração. Não usar reset, baseline, remoção automática ou desabilitar constraints para contornar o erro.

Os testes de migração usam schemas exclusivos criados pelo próprio teste, aplicam V1–V3 e exercitam a atualização até V5. Eles validam preservação de dados, rollback com colisões/inválidos e constraints posteriores; removem somente seus schemas temporários, sem limpar o banco de testes.
