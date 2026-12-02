# Insomnia — Loja 3D v2

Importe `loja-virtual-insomnia.json`. A coleção anterior foi preservada em `legacy/loja-virtual-v1.json` apenas como histórico; seus contratos não são mais atendidos.

Em **Catálogo público — pronta entrega disponível**, troque a modalidade para consultar encomendas. Com o token administrativo, **ADMIN — totais das filas** mostra os três totais. **ADMIN — pedidos por fila** abre a lista correspondente a `ANALISE`, `PRODUCAO` ou `EXPEDICAO`.

1. Configure `base_url`, email e senha fictícios no ambiente local do Insomnia. Cadastro exige 10–72 caracteres e até 72 bytes UTF-8; login também respeita o teto em bytes. Nunca exporte segredos.
2. Cadastre a conta; copie `accessToken` para `token`. Complete CPF válido/telefone e crie endereço próprio. CPF com máscara é normalizado; o mesmo documento em outra conta retorna 409. Use dados fictícios diferentes entre contas.
3. Consulte catálogo e ajuste IDs do SKU/endereço. Cote o frete e copie `referencia` para `cotacao_id`.
4. Gere um UUID para `idempotency_key`. Reenvie a mesma chave e corpo para testar a repetição segura. Troque a chave para uma compra nova.
5. O checkout real exige Mercado Pago e Correios configurados. Sem isso, espere 503; não há endpoints de aprovação local.
6. Para administração, faça login com o usuário criado pelo bootstrap e substitua o token. Produção e expedição só avançam quando as regras permitem.
7. Antes de editar produto/estoque, execute **ADMIN — obter produto e versões antes de editar**. Copie `versao` para `produto_versao`; localize o SKU cujo `id` corresponde a `sku_id` e copie sua `versao` para `sku_versao`. Preencha números, sem aspas. Essas variáveis começam vazias de propósito; não use versões presumidas. Adapte o exemplo PUT ao snapshot real, preservando IDs e versões de cada SKU existente.
8. Se receber `409 EDICAO_DESATUALIZADA`, recarregue o produto e revise toda a alteração, inclusive estoque, antes de reenviar. Não troque só a versão para salvar um saldo antigo. Criação omite versões; SKUs novos também omitem IDs.
9. Após upload, copie o último segmento de `url` para `imagem_nome` e execute **Imagem pública — miniatura dimensionada**. O cadastro conserva a URL original; `tamanho=miniatura` é usado somente na leitura.

## Ficha da peça e compra

- Em **Detalhe público**, copie o slug para `produto_slug` e o ID de uma de suas opções para `sku_id`. **Compartilhar variação — HTML com prévia** retorna HTML com a URL da variação, seu nome e a foto quando disponível.
- Em **Estimar frete por CEP antes do cadastro**, preencha `cep_destino` com oito dígitos e `quantidade` de acordo com a disponibilidade. O corpo equivale a `{"cep":"01001000","skuId":1,"quantidade":1}`. A resposta pública contém serviços e valores estimados. Para concluir a compra, faça login, complete o perfil e salve o endereço. Execute **Cotar frete — salvar referencia em cotacao_id** para o carrinho completo.
- No cadastro ou edição administrativa, envie até oito URLs de upload em `imagens` do SKU, na ordem de exibição. A lista é independente de `imagens` do produto. Defina `comprimentoPecaCm`, `larguraPecaCm` e `alturaPecaCm` em conjunto. Os campos de dimensão sem `Peca` correspondem à embalagem. Na edição, copie as imagens, medidas, versões e saldos do snapshot corrente antes de alterar os campos desejados.

## Recuperação de senha

1. Execute **Solicitar recuperação de senha — resposta neutra** com `email`. Com envio configurado, espere `202` e `message` neutra, sem confirmação de existência da conta ou de entrega. Sem Resend configurado, espere `503 RECUPERACAO_INDISPONIVEL`.
2. Em homologação, use uma caixa postal e conta de teste autorizadas. Copie somente o token de `/redefinir-senha#token=...` para `recuperacao_token` no ambiente local do Insomnia; preencha `nova_password` com a senha fictícia escolhida. Não há endpoint público para consultar tokens. As duas variáveis são exportadas vazias de propósito.
3. Execute **Redefinir senha — consumir token recebido**. Sucesso retorna `204` sem corpo. USER exige mínimo de 10 caracteres, ADMIN de 12, ambos no máximo 72 bytes UTF-8. A confirmação da senha é da UI, não do payload. Token inválido, expirado ou usado retorna `400 RECUPERACAO_INVALIDA`.
4. Confirme que a senha antiga e o Bearer anterior deixaram de funcionar; faça login com a nova senha e atualize `token`. Links anteriores também ficam inválidos. Não há login automático. Limpe `recuperacao_token` e `nova_password` após o teste e nunca exporte seus valores.

O link vence em 30 minutos. Solicitações por email respeitam uma por minuto e cinco por hora, mantendo `202`; por IP são vinte solicitações por hora e trinta redefinições por quinze minutos, com `429 LIMITE_RECUPERACAO`. O backend usa o IP remoto; adicionar `X-Forwarded-For` não troca a identidade do limite. A [homologação Resend](../../docs/homologacao.md#resend--recuperação-de-senha) continua separada dos testes controlados.

As respostas de erro têm `code` e mensagem segura; listas vazias usam 200. `400 VALIDACAO` retorna em `message` até oito mensagens PT-BR dos DTOs, sem duplicatas, em ordem alfabética e sem valores rejeitados. Para conferir, envie um cadastro com email vazio: a mensagem inclui `O email é obrigatório.`. `SENHA_INVALIDA` mantém prioridade para o limite BCrypt; campos desconhecidos continuam retornando `JSON_INVALIDO`. IDs e valores calculados não entram em DTOs de criação. O upload usa multipart no campo `arquivo` (PNG/JPEG até 5 MiB); detalhe tem até 1200 px/5 MiB e miniatura até 480 px/1 MiB. `reservaAtiva`/`expiraEm` do pedido são somente leitura; exiba o prazo apenas enquanto a reserva estiver ativa e futura. Para operações financeiras reais, consulte [homologação](../../docs/homologacao.md).

Para verificar ausências, consulte produto, família, pedido ou endereço com um ID inexistente: espere `404 NAO_ENCONTRADO` e `Recurso não encontrado.`. Pedidos e endereços de outra conta retornam o mesmo resultado. Regras de negócio conservam `400 INVALIDO`, com mensagens específicas e seguras; duplicidade conserva `409 CONFLITO`. Erros de consistência interna permanecem `500 INTERNO`.
