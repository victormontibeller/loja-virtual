# Insomnia — Loja 3D v2

Importe `loja-virtual-insomnia.json`. A coleção anterior foi preservada em `legacy/loja-virtual-v1.json` apenas como histórico; seus contratos não são mais atendidos.

1. Configure `base_url`, email e senha fictícios no ambiente local do Insomnia. Cadastro exige 10–72 caracteres e até 72 bytes UTF-8; login também respeita o teto em bytes. Nunca exporte segredos.
2. Cadastre a conta; copie `accessToken` para `token`. Complete CPF válido/telefone e crie endereço próprio. CPF com máscara é normalizado; o mesmo documento em outra conta retorna 409. Use dados fictícios diferentes entre contas.
3. Consulte catálogo e ajuste IDs do SKU/endereço. Cote o frete e copie `referencia` para `cotacao_id`.
4. Gere um UUID para `idempotency_key`. Reenvie a mesma chave e corpo para testar a repetição segura. Troque a chave para uma compra nova.
5. O checkout real exige Mercado Pago e Correios configurados. Sem isso, espere 503; não há endpoints de aprovação local.
6. Para administração, faça login com o usuário criado pelo bootstrap e substitua o token. Produção e expedição só avançam quando as regras permitem.
7. Antes de editar produto/estoque, execute **ADMIN — obter produto e versões antes de editar**. Copie `versao` para `produto_versao`; localize o SKU cujo `id` corresponde a `sku_id` e copie sua `versao` para `sku_versao`. Preencha números, sem aspas. Essas variáveis começam vazias de propósito; não use versões presumidas. Adapte o exemplo PUT ao snapshot real, preservando IDs e versões de cada SKU existente.
8. Se receber `409 EDICAO_DESATUALIZADA`, recarregue o produto e revise toda a alteração, inclusive estoque, antes de reenviar. Não troque só a versão para salvar um saldo antigo. Criação omite versões; SKUs novos também omitem IDs.
9. Após upload, copie o último segmento de `url` para `imagem_nome` e execute **Imagem pública — miniatura dimensionada**. O cadastro conserva a URL original; `tamanho=miniatura` é usado somente na leitura.

As respostas de erro têm `code` e mensagem segura; listas vazias usam 200. `400 VALIDACAO` retorna em `message` até oito mensagens PT-BR dos DTOs, sem duplicatas, em ordem alfabética e sem valores rejeitados. Para conferir, envie um cadastro com email vazio: a mensagem inclui `O email é obrigatório.`. `SENHA_INVALIDA` mantém prioridade para o limite BCrypt; campos desconhecidos continuam retornando `JSON_INVALIDO`. IDs e valores calculados não entram em DTOs de criação. O upload usa multipart no campo `arquivo` (PNG/JPEG até 5 MiB); detalhe tem até 1200 px/5 MiB e miniatura até 480 px/1 MiB. `reservaAtiva`/`expiraEm` do pedido são somente leitura; exiba o prazo apenas enquanto a reserva estiver ativa e futura. Para operações financeiras reais, consulte [homologação](../docs/homologacao.md).

Para verificar ausências, consulte produto, família, pedido ou endereço com um ID inexistente: espere `404 NAO_ENCONTRADO` e `Recurso não encontrado.`. Pedidos e endereços de outra conta retornam o mesmo resultado. Regras de negócio conservam `400 INVALIDO`, com mensagens específicas e seguras; duplicidade conserva `409 CONFLITO`. Erros de consistência interna permanecem `500 INTERNO`.
