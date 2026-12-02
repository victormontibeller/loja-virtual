# API e contratos

Os caminhos dos endpoints abaixo são relativos a `/api`. Controllers, DTOs e OpenAPI gerado pelo aplicativo são a fonte executável do contrato; esta página explica regras de uso. A exportação em `docs/openapi.json` é um snapshot e precisa ser atualizada quando o contrato mudar.

## Recursos

| Interface | Uso |
| --- | --- |
| `POST /auth/register`, `POST /auth/login` | Cadastro próprio e autenticação |
| `POST /auth/recuperacao-senha` | Solicitar link de recuperação; resposta neutra `202` |
| `POST /auth/redefinicao-senha` | Consumir token e definir nova senha; sucesso `204` |
| `GET /familias` | Famílias ativas |
| `GET /produtos?busca=&familiaId=&modalidade=ENCOMENDA&disponivel=true&page=0&size=12` | Catálogo público paginado com filtros opcionais |
| `GET /produtos/{slug}` | Produto e SKUs com galerias e medidas da peça |
| `GET /produtos/{slug}/compartilhar?sku={id}` | HTML público para compartilhar a variação com prévia |
| `POST /fretes/estimativas` | Estimativas públicas dos Correios para um CEP, SKU e quantidade |
| `GET /integracoes/status` | Disponibilidade dos provedores e identificação da fixture |
| `GET/PUT /me` | Perfil próprio |
| `PUT /me/dados-compra` | Atualizar CPF e telefone do comprador autenticado |
| `GET/POST /me/enderecos`, `GET/PUT/DELETE /me/enderecos/{id}` | Endereços próprios |
| `POST /fretes/cotacoes` | Ofertas de entrega para endereço e itens |
| `POST /checkouts` | Criação/recuperação idempotente do pedido |
| `GET /me/pedidos`, `GET /me/pedidos/{id}` | Pedidos próprios |
| `POST /me/pedidos/{id}/cancelamento` | Cancelamento ou solicitação |
| `GET /admin/produtos/{id}` | Snapshot administrativo do produto, SKUs e suas versões |
| `/admin/familias`, `/admin/produtos`, `/admin/skus/{id}/estoque`, `/admin/imagens` | Gestão administrativa do catálogo |
| `GET /media/{nome}?tamanho=miniatura` | Miniatura pública; omitir tamanho retorna detalhe |
| `GET /admin/pedidos/resumo` | Totais das filas de produção, expedição e análise |
| `GET /admin/pedidos?fila=EXPEDICAO` | Pedidos paginados da fila escolhida. Omitir `fila` lista todos os pedidos |
| `/admin/pedidos/**` | Consulta, produção, expedição, entrega e reembolso |
| `POST /webhooks/mercadopago` | Recepção de evento assinado |

Os métodos e formatos administrativos completos estão no Swagger e na [coleção Insomnia](../backend/insomnia/README.md). Não usar contratos guardados em `frontend/legacy/`.

## Filtros do catálogo

O catálogo combina os parâmetros antes da paginação. `modalidade` aceita `PRONTA_ENTREGA` e `ENCOMENDA`. Com `disponivel=true`, pelo menos um SKU ativo deve ter limite por pedido positivo e saldo físico superior ao reservado, na pronta entrega, ou capacidade superior às unidades pendentes, na encomenda. Quando os dois filtros estão presentes, o mesmo SKU deve atender aos dois critérios. Omitir `disponivel` ou enviar `false` inclui também as peças esgotadas. A resposta de cada produto continua trazendo suas opções públicas ativas. A ordenação por nome aceita `sort=nome,asc` ou `sort=nome,desc` e desempata por ID.

## Filas administrativas

Um administrador pode consultar `GET /admin/pedidos/resumo` para obter `{"producao":0,"expedicao":0,"analise":0}` com os totais atuais de toda a loja. A lista `GET /admin/pedidos?fila=...` usa os mesmos critérios do resumo e começa pelos pedidos mais antigos.

| Fila | Critério |
| --- | --- |
| `PRODUCAO` | Pagamento aprovado, entrega aguardando envio e produção aguardando ou em andamento. Exclui cancelados e solicitações de cancelamento. Equivale a `GET /admin/producao`. |
| `EXPEDICAO` | Pagamento aprovado, entrega aguardando envio e produção concluída ou dispensada. Exclui cancelados e solicitações de cancelamento. |
| `ANALISE` | Pagamento em revisão, inclusive após envio ou por confirmação tardia de pedido cancelado, ou pagamento aprovado com cancelamento solicitado. Um pedido que já entrou em reembolso ou foi estornado sai da fila. |

A revisão após envio exige conferência. O reembolso administrativo continua condicionado à entrega aguardando envio.

## Entrada e saída

Nos corpos JSON, envie campos inteiros como IDs e quantidades usando a notação inteira, por exemplo `2`. Valores como `2.5` e `2.0` nesses campos retornam `400 JSON_INVALIDO`. Preços e medidas decimais seguem a precisão do respectivo DTO.

Cadastro aceita nome, email e password; nunca `clienteId` ou role. Senha de cadastro deve ter 10–72 caracteres e no máximo **72 bytes UTF-8**; login aplica o mesmo teto em bytes. Acentos e emojis podem ocupar mais de um byte. Acima do teto a API responde `400 SENHA_INVALIDA` com mensagem fixa explicativa, antes do encoder/autenticador. Não truncar ou normalizar a senha. Token inclui `expiresIn` em segundos. O comprador não envia preço, saldo reservado, total ou status.

`PUT /me` aceita CPF válido com 11 dígitos ou máscara completa (`000.000.000-00` descreve apenas o formato, não um CPF válido). A validação precede a normalização. Persistência e resposta usam 11 dígitos; ausência resulta em `null`. A unicidade do banco vale também para chamadas concorrentes: se outra conta usa o mesmo CPF, a resposta é `409 CONFLITO`, sem revelar o titular. Atualizar perfil não substitui os endereços.

No carrinho autenticado, `PUT /me/dados-compra` recebe os campos obrigatórios `cpf` e `telefone` e retorna o perfil atualizado. O CPF segue a validação e a normalização de `PUT /me`. O telefone deve conter de 10 a 15 dígitos com DDD. O servidor trava o registro do próprio comprador durante a gravação, preservando o nome vigente, inclusive quando outra aba acaba de editá-lo. O endereço próprio é criado com `POST /me/enderecos` ou atualizado com `PUT /me/enderecos/{id}`. Após salvar o endereço, o cliente calcula o frete do carrinho completo.

Cotação recebe `enderecoId` e itens `{skuId, quantidade}`. A resposta fornece referência, subtotal, frete, total, prazo e validade. Checkout recebe `{cotacaoId, enderecoId, itens}` e cabeçalho `Idempotency-Key` de 16 a 100 caracteres alfanuméricos, `_` ou `-`. Repetição de mesma chave/conteúdo retorna a mesma compra; conteúdo divergente retorna 409.

`PedidoView.reservaAtiva` é um booleano somente leitura, assim como `expiraEm`. Use ambos para apresentar a reserva: mostre a data somente com pagamento `PENDENTE`, `reservaAtiva=true`, expiração futura e sem cancelamento ou solicitação de cancelamento. A duração inicial vem da configuração do servidor; não fixe 30 minutos no cliente. Repetir o checkout mantém pedido, valores e expiração. `pagamento`, `producao` e `entrega` continuam sendo estados independentes.

## Estimativa pública e compartilhamento

`POST /fretes/estimativas` recebe, por exemplo, `{"cep":"01001000","skuId":1,"quantidade":2}`. Use oito dígitos no CEP e o ID de uma opção ativa no catálogo público. A quantidade inteira vai de 1 a 100 e respeita o limite por pedido e o saldo ou capacidade disponível. A resposta é uma lista de serviços com `servico`, `valor`, `prazoDias` de transporte, `prazoPreparacao` em dias úteis e `entregaEstimada` em formato ISO. Apenas a cotação autenticada emite uma referência que pode ser usada no checkout. Consultar a estimativa não reserva estoque nem grava uma cotação.

O limite é de 12 consultas por IP remoto e 120 por instância a cada minuto. Excesso retorna `429 LIMITE_ESTIMATIVA_FRETE`. SKU fora do catálogo público retorna 404. Limite por pedido ou saldo insuficiente retorna 409. A integração usa as medidas e o peso **embalados** de cada unidade e informa indisponibilidade quando o provedor não está configurado.

`GET /produtos/{slug}/compartilhar?sku={id}` devolve `text/html` com metadados Open Graph no HTML inicial e um link para `/produto/{slug}?sku={id}` no frontend. Para um SKU ativo, a prévia usa o nome da peça com material, cor e tamanho e a primeira foto da opção, recorrendo à primeira foto geral quando necessário. Quando não há foto, o HTML omite `og:image`. O comprador pode consultar uma opção ativa esgotada. Um ID ausente do catálogo público daquele produto abre a ficha com aviso e exige nova escolha. Um produto fora do catálogo público retorna 404.

## Recuperação de senha

Os dois endpoints são públicos e rejeitam campos desconhecidos. `POST /auth/recuperacao-senha` recebe `{"email":"comprador@example.test"}`. Com envio configurado, responde `202` com o mesmo corpo para contas existentes, inexistentes e solicitações limitadas por email:

```json
{"message":"Se houver uma conta com esse e-mail, você receberá as instruções para redefinir sua senha."}
```

O `202` confirma o processamento da solicitação, sem comprovar envio ou entrega na caixa postal. Configuração ausente retorna `503 RECUPERACAO_INDISPONIVEL` uniformemente. A fila trata indisponibilidade posterior do Resend sem expor seu conteúdo ao solicitante.

`POST /auth/redefinicao-senha` recebe `{"token":"<token do link recebido>","password":"<nova senha>"}` e retorna `204` sem corpo. A nova senha exige mínimo de 10 caracteres para USER, 12 para ADMIN e máximo de 72 bytes UTF-8, sem normalização ou truncamento. A confirmação da senha pertence ao formulário, não ao contrato da API. Token inválido, expirado ou usado retorna `400 RECUPERACAO_INVALIDA`; validação da senha mantém os contratos de entrada existentes, inclusive `SENHA_INVALIDA` para excesso de bytes.

O link dura 30 minutos e só permite uma redefinição. Após sucesso, todos os links e JWTs anteriores da conta ficam inválidos; o cliente deve autenticar novamente. A API não emite token de login na redefinição. O aviso de alteração de senha segue pela fila, sem incluir a senha.

Solicitações são limitadas a uma por minuto e cinco por hora por email, sem diferença na resposta `202`. Limites por IP são vinte solicitações por hora e trinta redefinições por quinze minutos; excesso retorna `429 LIMITE_RECUPERACAO` no envelope comum. O backend considera o IP remoto da conexão, não cabeçalhos de encaminhamento arbitrários.

O frontend recebe `/redefinir-senha#token=...`, retira o fragmento e conserva o token somente em memória. Reabrir o link é necessário após recarregar a tela. Não colocar esse token em query string, Bearer ou armazenamento persistente. A coleção Insomnia disponibiliza variáveis locais vazias para o token e a nova senha; não exportar seus valores.

## Edição administrativa com versão

1. Consulte `GET /admin/produtos/{id}`. Preserve o snapshot que originou o formulário, incluindo `versao` do produto e `id`/`versao` de cada SKU existente.
2. Em `PUT /admin/produtos/{id}`, envie a versão do produto e as versões de todos os SKUs existentes enviados. SKUs novos omitem `id` e `versao`. Os demais campos editáveis seguem o contrato; campos calculados como `reservado`/`pendentes` não são entrada. SKUs existentes omitidos são inativados, não excluídos.
3. Em `PUT /admin/skus/{id}/estoque`, envie `{estoque, versao}`; a versão é a do SKU obtida na consulta. O saldo físico não pode ser menor que as reservas existentes.
4. Uma venda, reserva ou outra edição pode tornar o snapshot obsoleto. A API responde `409 EDICAO_DESATUALIZADA` e mantém o estado corrente; recarregue e revise **todos** os valores antes de reenviar. Não atualize apenas o número de versão para forçar a gravação de um saldo antigo. Disputas detectadas no flush também podem retornar o conflito genérico `409 CONFLITO`.

Criação de produto e de SKU omite `versao`; ela não é um valor inicial escolhido pelo cliente. Na edição, versão ausente é entrada inválida. Os números devolvidos pelo servidor precisam acompanhar o snapshot correspondente; não assumir `0` ou incrementar manualmente.

A [coleção Insomnia](../backend/insomnia/loja-virtual-insomnia.json) inclui a consulta administrativa e as variáveis `produto_versao`/`sku_versao`, inicialmente vazias. Preencha-as com números extraídos da resposta real: `produto_versao = versao` e `sku_versao = skus[id == sku_id].versao`. Adapte o exemplo agregado aos SKUs reais antes de enviar.

## Galeria e medidas por variação

`SkuInput` e `SkuView` usam `imagens` para a lista ordenada de até oito URLs de mídia da opção. Essa galeria é independente das até oito imagens do produto. Faça os uploads primeiro e envie as URLs retornadas em ordem. Cada item deve ser uma URL PNG local em `/api/media/`, única na galeria do SKU. Uma lista vazia seleciona as fotos gerais para exibição.

`comprimentoPecaCm`, `larguraPecaCm` e `alturaPecaCm` representam a peça sem embalagem. Envie as três medidas positivas, de 0,01 a 9.999,99 cm com até duas casas decimais, ou as três como `null`. Para limpar as medidas de um SKU, envie também a lista de imagens atual. Requisições legadas que omitem o conjunto de fotos e medidas preservam a ficha cadastrada. Os campos `comprimentoCm`, `larguraCm`, `alturaCm` e `pesoGramas` continuam representando o volume utilizado pelos Correios. A edição mantém as versões de produto e SKU retornadas na leitura administrativa.

## Imagens

`POST /admin/imagens` recebe multipart `arquivo` PNG/JPEG de até 5 MiB. O conteúdo é validado e recodificado para PNG, mantendo proporção e transparência; a resposta continua `{url}`. O detalhe tem até 1200 px por dimensão e 5 MiB; a miniatura, até 480 px e 1 MiB. Se necessário, as dimensões são reduzidas adicionalmente para respeitar o teto de bytes. Não há ampliação de imagens pequenas nem corte de produto.

`GET /media/{nome}` e `?tamanho=detalhe` retornam o detalhe; `?tamanho=miniatura` retorna a derivada menor. Valores de tamanho diferentes são inválidos. São URLs públicas; não envie token de sessão. O cadastro do produto conserva a URL original sem o parâmetro. As respostas incluem `ETag`, `Last-Modified`, `Content-Length` e cache público; uma requisição condicional pode retornar 304. PNGs antigos são dimensionados sob demanda, preservando o arquivo original.

## Paginação e erros

Listas vazias retornam 200. Páginas usam:

```json
{"content": [], "number": 0, "size": 12, "totalElements": 0, "totalPages": 0}
```

`page` começa em zero; o limite máximo configurado é 100 itens. O frontend usa 12 no catálogo. Erros, inclusive 401/403, seguem:

```json
{
  "timestamp": "2026-10-20T12:00:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "COTACAO_INVALIDA",
  "message": "Cotação expirada ou carrinho/endereço alterado. Calcule novamente.",
  "path": "uri=/api/checkouts"
}
```

O exemplo é ilustrativo; não é evidência de uma chamada executada. O campo `path` usa o prefixo `uri=` em todos os handlers atuais. Erros 400 representam entrada inválida; 401 ausência de autenticação válida; 403 acesso negado; 404 recurso não encontrado; 409 conflito de estado/integridade; 429 limite de solicitações; 503 indisponibilidade de integração. A UI usa mensagens orientadas à ação sem refletir payload externo.

Em `400 VALIDACAO`, `message` reúne até oito mensagens literais das restrições dos DTOs, em PT-BR, sem duplicatas e em ordem alfabética. Exemplo: `O email é obrigatório.`. Valores rejeitados não aparecem na resposta. Mensagens interpoladas, chaves de tradução e erros sem uma restrição de DTO reconhecida conservam a resposta genérica. O limite de senha em bytes mantém prioridade e o código `SENHA_INVALIDA`. JSON inválido ou com campos desconhecidos continua retornando `JSON_INVALIDO`, sem refletir nomes ou valores enviados. O envelope e os tipos Angular permanecem iguais; consumidores devem exibir `message`, sem depender do texto para decidir o fluxo.

## Sincronização dos contratos

Recursos solicitados inexistentes usam `404 NAO_ENCONTRADO` com a mensagem fixa `Recurso não encontrado.`; pedidos e endereços alheios devolvem o mesmo resultado. SKU indicado na edição que não pertence ao produto também retorna 404. Regras inválidas dos serviços conservam `400 INVALIDO`, agora com mensagens fixas e específicas, sem nomes de campos arbitrários ou valores recebidos. Duplicidade conserva `409 CONFLITO`; autenticação continua em 401. Referências persistidas quebradas e erros de programação permanecem `500 INTERNO`, sem detalhes técnicos; não são convertidos indiscriminadamente em 404. Configuração inválida de serviço dos Correios é indisponibilidade (`503 FRETE_NAO_CONFIGURADO`), não erro do comprador.

Esta padronização não altera campos de entrada/saída nem o envelope de erro. O consumidor Angular continua exibindo `message` pelo tratamento compartilhado da API; os tipos não exigem alteração. O OpenAPI já documenta 400/401/404/409/500/503 e deve continuar sendo conferido pelo teste de contrato.

Ao modificar DTOs ou endpoints, atualizar na mesma entrega: código/validação, OpenAPI, `docs/openapi.json`, `backend/insomnia/loja-virtual-insomnia.json`, tipos e consumidores Angular e regressões. Com a API de desenvolvimento em execução, conferir `/api/v3/api-docs` antes de exportar. Não introduzir alteração de contrato apenas para acomodar estilo visual.

Os parâmetros paginados são `page`, `size` e `sort`, nunca um objeto `p`. Os controllers usam `@ParameterObject` para documentar o binding real de `Pageable`. O `OpenApiConfig` compartilha o schema `ErrorResponse` nas respostas de erro; não inferir esses payloads a partir do retorno de sucesso. Os códigos comuns documentados não significam que toda operação produza todos eles em sua jornada normal.

Para regenerar o snapshot sem iniciar um servidor, configurar o PostgreSQL exclusivo do [guia de testes](08_TESTES.md) e executar a partir da raiz do repositório:

```sh
cd backend
./mvnw test -Dtest=OpenApiContratoTest -Dloja.openapi-export=../docs/openapi.json
```

Esse teste verifica paginação, envelope de erro contra uma resposta 401 real, versões administrativas, reserva ativa e parâmetros/resposta binária de mídia antes de exportar. A exportação é opcional e existe somente no código de teste; revisar o diff do JSON antes de entregar.

A URL do catálogo no frontend conserva busca, família, filtros e página no recarregamento e no histórico do navegador.
