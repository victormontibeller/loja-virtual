# Revisão do backend da loja de impressões 3D

> **Registro histórico — 08/10/2026.** Achados e referências pertencem ao CRUD anterior, na base indicada neste documento. Para regras atuais, consulte o [índice normativo](README.md); não trate esta auditoria como descrição ou validação da aplicação atual.

Avaliação de 8 de outubro de 2026. Escopo definido: venda de peças prontas, pagamento online com Mercado Pago e entrega pelos Correios. A arquitetura atual é aproveitável, mas o backend ainda não está pronto para publicação nem para congelar o contrato do frontend. Os primeiros bloqueadores são autorização, integridade dos pedidos e confirmação de pagamentos.

Esta entrega contém diagnóstico, reproduções e proposta de implementação. Nenhuma correção de produção, integração externa ou publicação foi realizada nesta etapa.

## Estado atual

O projeto é um monólito Spring Boot com camadas controller, service, repository, model, DTO e mapper. Existem cadastros de clientes, endereços, famílias e produtos, pedidos com itens, registro local de pagamentos e autenticação JWT. Há paginação, Bean Validation, OpenAPI e profiles separados para desenvolvimento, teste e produção.

Pontos a preservar:

- O preço efetivo do item vem do produto no banco. Enviar `precoUnitario=0.01` para um produto de R$ 50,00 resultou corretamente em R$ 100,00 para duas unidades.
- Valores monetários usam `BigDecimal`; CPF, códigos e associação pagamento/pedido têm restrições de unicidade no modelo.
- As mensagens de exceções sensíveis já são fixas. A reprodução de CPF duplicado retornou `409` com `Registro duplicado.`.
- As transações ficam nos serviços e `open-in-view` está desabilitado.
- Senhas usam BCrypt; não existe cadastro público de administrador. DELETE com USER retornou `403`.

Ainda não existem estoque, imagens de produtos, variações vendáveis, cotação de frete, checkout externo, webhook, recuperação de senha, migrações versionadas, imagem Docker ou pipeline de publicação no repositório inspecionado.

Base: commit `05a31b4` mais alterações locais preexistentes. `SecurityConfig`, `EnderecoRepository`, os arquivos do Insomnia e `.ai/` já tinham alterações e foram preservados. Em particular, a liberação de todos os GETs pertence ao estado local avaliado; não foi introduzida nesta revisão.

## Bloqueadores reproduzidos

P1 significa corrigir antes de expor a loja. As referências abaixo usam caminhos relativos à raiz do repositório.

### P1 Dados pessoais e pedidos acessíveis sem autenticação

**Evidência:** GETs anônimos de `/api/clientes`, `/api/enderecos`, `/api/pedidos/{id}` e `/api/pagamentos/pedido/{id}` retornaram `200`. A listagem de clientes contém CPF, email, telefone, nascimento e endereços.

**Origem:** `src/main/java/com/loja/virtual/config/SecurityConfig.java:55` libera qualquer GET.

**Impacto:** qualquer visitante pode consultar dados pessoais e comerciais por listagem ou enumeração de IDs.

**Correção:** liberar anonimamente apenas autenticação, catálogo público de itens ativos e endpoints operacionais estritamente necessários. Clientes, endereços, pedidos e pagamentos precisam de autenticação e filtro de proprietário. Administradores podem consultar o conjunto completo.

### P1 Compradores executam operações administrativas e sobre terceiros

**Evidência:** uma conta criada publicamente com role USER e sem cliente vinculado criou famílias e produtos, criou pedidos em nome de outro cliente, confirmou pedido sem pagamento e marcou envio; todas as operações retornaram `200` ou `201`.

**Origem:** `SecurityConfig.java:56-57` exige ADMIN apenas em DELETE; `service/PedidoService.java:56-80` e `service/ClienteService.java:48-58` resolvem IDs sem escopo do usuário. Caminhos de service/config abreviados nesta seção pertencem a `src/main/java/com/loja/virtual/`.

**Impacto:** alteração do catálogo, de preços, dados e andamento das compras por qualquer conta.

**Correção:** matriz explícita de permissões e autorização no serviço. Dados de cliente devem vir da identidade autenticada nas operações do comprador. Mudanças no catálogo e operações de expedição são administrativas. Testar usuário A tentando ler e alterar recursos de B, além de acesso anônimo.

### P1 Cadastro público permite reivindicar um cliente existente

**Evidência:** POST `/api/auth/register` com `clienteId` de um cadastro sem conta vinculada retornou `200` e token associado àquele cliente, sem comprovação de titularidade.

**Origem:** `service/AuthService.java:36-53` aceita o ID fornecido pelo visitante e verifica somente existência e ausência de outra conta.

**Impacto:** o vínculo não prova identidade; apenas acrescentar filtros por cliente aos demais endpoints não resolve esse caminho de apropriação.

**Correção:** cadastro público cria conta e cliente próprio de forma transacional. Vinculação de um cadastro legado requer convite ou verificação apropriada; remover `clienteId` do cadastro público comum. Ter cliente ativo precisa ser pré-condição para checkout.

### P1 Pagamentos são aprovados e estornados sem movimentação financeira

**Evidência:** POST `/api/pagamentos` com apenas `pedidoId` e `formaPagamento=PIX` retornou `201/APROVADO`. PATCH de estorno retornou `200/ESTORNADO`, ambos com USER, sem contato com operadora.

**Origem:** `service/PagamentoService.java:43-49` e `:63-68`; `controller/PagamentoController.java:23-40`.

**Impacto:** uma declaração do comprador é tratada como dinheiro recebido. Estorno local também não comprova devolução de dinheiro.

**Correção:** substituir essa operação por criação de tentativa de checkout. Somente confirmação autenticada e reconciliada com o provedor pode aprovar pagamento. Estorno administrativo deve solicitar a operação ao provedor e acompanhar seu resultado. Validar valor, moeda, vendedor e referência do pedido. Processar notificações repetidas sem duplicar efeitos.

### P1 Transições de pedido podem violar as regras existentes

**Evidência:** pedido ENVIADO foi cancelado por `/cancelar`, embora `/status` permita apenas ENVIADO → ENTREGUE. Um pedido ENTREGUE sem pagamento registrado recebeu POST de pagamento e voltou a CONFIRMADO.

**Origem:** `service/PedidoService.java:94-108` não usa `validarTransicaoStatus`; `service/PagamentoService.java:35-48` rejeita somente CANCELADO e força CONFIRMADO.

**Impacto:** estado operacional inconsistente e risco de envio, cancelamento e reembolso divergirem do histórico real.

**Correção:** centralizar transições, separar estado financeiro de estado de entrega e tratar pagamento tardio explicitamente. Manter estados terminais protegidos. Cobrir concorrência entre cancelamento, aprovação e expedição com transação e controle de versão ou bloqueio.

### P1 Checkout aceita endereço alheio e produto indisponível

**Evidência:** pedido para cliente A com endereço de B e produto INATIVO foi criado com `201`. O produto INATIVO também apareceu em GET público.

**Origem:** `service/PedidoService.java:57-75` verifica existência, mas não proprietário ou status; `service/ProdutoService.java:25-36` não filtra disponibilidade pública.

**Impacto:** pedidos inconsistentes e venda de itens retirados do catálogo. O modelo nem possui estoque para impedir venda além da quantidade disponível.

**Correção:** validar conta/cliente, endereço de entrega próprio e ativo, produto e categoria disponíveis; reservar estoque atomicamente no checkout. Manter cópia dos dados comerciais e de entrega no pedido para que alterações cadastrais futuras não modifiquem a compra.

### P1 Atualizações de cadastro removem ou sobrescrevem endereços

**Evidência:** PUT de cliente sem `enderecos` retornou `200` e apagou seu endereço existente; GET posterior retornou `404`. POST `/api/enderecos` contendo o ID de outro endereço existente retornou `201`, mas sobrescreveu a linha existente.

**Origem:** `mapper/ClienteMapper.java:40-44` limpa a coleção com `orphanRemoval=true` em `model/Cliente.java:46`; `mapper/EnderecoMapper.java:44` copia o ID recebido para a entidade criada.

**Impacto:** perda de endereços e criação com semântica de atualização. Pedidos referenciam o endereço mutável, afetando também a preservação da entrega histórica.

**Correção:** retirar endereços do comando de atualização básica de cliente; atualizá-los por operações explícitas com checagem de proprietário. Nunca copiar ID recebido em POST. IDs e campos calculados devem ser de saída. Preservar snapshot do endereço no pedido.

## Ajustes necessários no contrato do frontend

| Prioridade | Resultado observado | Correção proposta |
| --- | --- | --- |
| P2 | POST privado sem token ou com token inválido retorna `403` sem JSON | Configurar entry point `401` e access denied `403`, ambos no contrato `ErrorResponse`, inclusive no filtro de segurança |
| P2 | JSON com `campoDesconhecido` é aceito, apesar de `@JsonIgnoreProperties(ignoreUnknown=false)` | Habilitar rejeição global de propriedades desconhecidas e cobrir DTOs de entrada; a anotação sozinha não assegura a configuração global |
| P2 | OpenAPI apresenta preço, subtotal e IDs de item sem `readOnly` | Aplicar as anotações exigidas ou separar records de entrada/saída. Preservar a regra de preço do servidor |
| P2 | `itens:[null]` retorna `500` | Usar validação de elemento, como `List<@NotNull @Valid ItemPedidoDTO>`, limitar quantidade de linhas e retornar `400` |
| P2 | `Location` de pagamento aponta para `/pagamentos/{id}`, que retorna `404` | Apontar para recurso realmente consultável ou implementar a consulta correspondente |
| P2 | Lista vazia de produtos retorna `404` | Propor `200` com `content:[]`; isso muda uma convenção expressa do AGENTS.md e precisa ser refletido nele junto da implementação |

Também convém definir envelope estável de paginação, filtros por categoria/preço/disponibilidade, ordenações permitidas, nomes estáveis de códigos de erro e unidade de `expiresIn` (atualmente milissegundos). DTOs de resposta e requests precisam refletir exatamente o que o frontend pode enviar. O campo `cpfCnpj` hoje valida somente CPF; decidir suporte a PJ sem prometer CNPJ no contrato atual.

## Performance e concorrência

Há risco estrutural de N+1: a página de clientes acessa a coleção de endereços para cada cliente (`ClienteMapper.java:16`), e a página de pedidos percorre itens e descrições dos produtos (`PedidoMapper.java:18` e `ItemPedidoMapper.java:17`). Famílias serializam toda a árvore recursivamente. São constatações de leitura; volume de SQL e latência não foram medidos nesta etapa.

Antes de otimizar, criar cenários representativos, contar queries e definir limites. Usar projeções para listagens e carregar associações em lote; não aplicar fetch de coleção diretamente a paginação sem verificar sua semântica. Paginar `/pedidos/cliente/{id}` e limitar a profundidade de famílias. Impedir ciclos de categoria, inclusive pai igual à própria família.

Não há `@Version` nem lock explícito para as transições de pedido. A restrição única de pagamento protege contra duas linhas para o mesmo pedido, mas não garante um fluxo idempotente nem resolve corrida entre pagamento e cancelamento. Testes concorrentes reais em PostgreSQL são necessários; nenhuma corrida foi reproduzida nesta rodada.

## Arquitetura proposta para o MVP

Manter o monólito Spring Boot e as camadas atuais. A organização já comporta o tamanho da loja. Separar as integrações por interfaces pequenas permite trocar o fornecedor preservando as regras da loja.

| Área | Implementação proposta | Resultado para o comprador |
| --- | --- | --- |
| Conta | Cadastro atômico, login, perfil próprio, endereços próprios, recuperação de senha | Comprar e consultar apenas os próprios dados |
| Catálogo | Nome, slug, descrição, imagens, categoria, status e filtros | Encontrar e entender a peça |
| SKU e estoque | Cada combinação vendável de material/cor/tamanho com código, preço, saldo e reserva | Comprar a variação disponível |
| Características 3D | Material, cor, dimensões, peso, acabamento e cuidados | Conhecer características e limitações da peça pronta |
| Checkout | Conferência de preços, frete, endereço, reserva, chave de idempotência | Ver o total final antes de pagar |
| Pagamentos | Interface `PagamentoGateway` e adaptador `MercadoPagoGateway` | Pagar via checkout do provedor |
| Entregas | Interface `FreteGateway` e adaptador `CorreiosGateway` | Cotar frete, ver prazo e rastreamento |
| Administração | Catálogo, estoque, pedidos, expedição, reembolsos e histórico de operações | Receber atendimento com rastreabilidade |

Para começar, cada produto pode ter um SKU padrão; opções só criam novos SKUs quando representarem estoque vendável diferente. Peso e dimensões para frete devem considerar embalagem. Peças prontas não exigem fila de impressão nem upload STL no MVP. Orçamentos, encomendas, cupons, avaliações e fidelidade ficam para evolução.

## Mercado Pago com integração substituível

Checkout Pro é a proposta inicial: o comprador paga no ambiente do Mercado Pago e retorna à loja, reduzindo o trabalho de interface de cobrança. A documentação oficial descreve esse fluxo de redirecionamento e os requisitos de configuração. [Visão geral do Checkout Pro](https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-preferences/overview).

O serviço de checkout dependerá de `PagamentoGateway`, com operações para iniciar checkout, consultar situação e solicitar reembolso. O adaptador traduz estados e identificadores externos para o domínio da loja. Os DTOs públicos retornam `pedidoId`, `checkoutUrl`, situação e expiração quando aplicável; não expõem classes do SDK. Configuração seleciona o provedor. Um futuro provedor ainda exigirá adaptador, credenciais, testes e homologação; a troca não se resume a mudar uma URL.

Fluxo proposto:

1. Validar comprador, endereço, disponibilidade e cotação de frete; calcular o total no backend.
2. Criar pedido com snapshot, reserva e tentativa de pagamento persistida, com referência externa única e expiração.
3. Iniciar checkout usando a tentativa persistida; falhas ou timeouts ficam recuperáveis, sem nova cobrança automática a cada repetição.
4. Receber webhook, validar autenticidade e persistir a recepção de forma durável. A confirmação HTTP só ocorre após aceitar duravelmente o evento.
5. Consultar o recurso no provedor e verificar vínculo, conta recebedora, valor, moeda e ambiente antes de aplicar o estado. Eventos repetidos ou fora de ordem não duplicam baixa de estoque, email ou reembolso.
6. O frontend consulta o pedido; parâmetros da URL de retorno nunca são prova de pagamento.
7. Expirar reservas e conciliar tentativas pendentes. Pagamentos tardios após expiração seguem tratamento explícito, sem prometer estoque inexistente.

A documentação oficial prevê validação de `x-signature`, novas tentativas de entrega e consulta ao recurso após a notificação. A implementação deve escolher uma modalidade do Checkout Pro e usar consistentemente seus endpoints e eventos, sem misturar os contratos de Orders e Preferences. [Notificações do Checkout Pro Orders](https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-orders/notifications?scope=prod).

O atual relacionamento de um pagamento por pedido deverá evoluir para registrar múltiplas tentativas e eventos, preservando a regra de não aplicar duas vezes a mesma liquidação. Usar restrições únicas para IDs externos e chaves de idempotência, além de uma tabela de eventos recebidos. Não manter transação de banco aberta durante chamadas HTTP lentas. Um job persistente no próprio monólito é suficiente inicialmente para conciliação e reprocessamento.

## Correios e evolução das entregas

As APIs oficiais de preço e prazo são restritas a clientes com contrato e serviços específicos habilitados. Isso precisa ser confirmado antes de prometer cotação automática direta. [API Preço](https://www.correios.com.br/atendimento/developers/manuais/manual-api-preco-1) e [API Prazo](https://www.correios.com.br/atendimento/developers/manuais/manual-api-prazo).

Definir CEP de origem, peso e dimensões embaladas, serviços habilitados e prazo de preparação. A cotação deve gerar uma referência com validade; o backend valida novamente sua aplicação ao carrinho e endereço antes de cobrar. Somar frete ao total e guardar serviço, preço e prazo no pedido. Falha do provedor deve tornar a opção indisponível, nunca resultar implicitamente em frete grátis.

O contrato de `FreteGateway` separa cotação de criação/consulta de remessa, conforme a capacidade disponível. Transportadora, retirada ou intermediador podem ser acrescentados depois. Sem contrato direto, avaliar um intermediador que opere Correios ou uma política de frete configurada explicitamente; não há alternativa escolhida nesta revisão.

## Preparação do servidor e do Hermes

`application-prod.properties:22` usa `ddl-auto=update`, embora o comentário indique validate. Para publicar: introduzir migrações versionadas, então mudar para validate; usar PostgreSQL em teste de integração e homologação. A linha Spring Boot 3.3 está fora de suporte open source desde o anúncio de 19/06/2025; selecionar uma linha atualmente suportada e validar compatibilidade de Security, springdoc e bibliotecas antes da publicação. Não foi realizada uma auditoria de CVEs. [Anúncio oficial do Spring](https://spring.io/blog/2025/06/19/spring-boot-3-3-13-available-now/).

Preparar estes entregáveis para o processo de publicação:

- Imagem de aplicação reproduzível com Java 21, usuário sem privilégios e versão identificável.
- Configuração de produção por variáveis/secrets, exemplo sem valores reais e exclusão de `.env` do Git.
- PostgreSQL persistente, migrações, backup e restauração ensaiada.
- HTTPS e proxy reverso, domínio público para webhook, origens CORS configuráveis e tratamento de headers do proxy.
- Health/readiness com detalhes restritos, logs sem token, senha ou CPF e alertas de erro e conciliação pendente.
- Pipeline com testes, build, verificação de dependências, homologação e smoke test após deploy.
- Procedimento de release e rollback compatível com migrações de banco; reverter imagem não reverte dados automaticamente.
- Bootstrap seguro do administrador e segregação de credenciais de teste e produção.

O padrão efetivo do servidor e do Hermes ainda não foi inspecionado. Não assumir Compose, Swarm, Kubernetes, nomes de redes ou proxy existente. Hermes poderá executar o procedimento documentado de release; decisões sobre autorização, estoque e confirmação financeira devem continuar determinísticas no backend.

## Ordem de implementação e critérios de aceite

| Etapa | Entrega | Critério de conclusão |
| --- | --- | --- |
| 1 | Segurança e integridade | Todos os P1 acima com testes de regressão; isolamento entre compradores; cadastro sem reivindicação de cliente alheio |
| 2 | Base de produção | Migrações e PostgreSQL, dependências suportadas, configuração e CI reproduzíveis |
| 3 | Catálogo e estoque | Imagens, SKU, disponibilidade pública, reserva concorrente e snapshots de pedido; duas compras não vendem a mesma última unidade |
| 4 | Frete e checkout | Cotação válida, total calculado no backend, referência de checkout estável e repetição sem duplicar pedido |
| 5 | Mercado Pago | Sandbox validado para aprovação, recusa, abandono, timeout, webhook inválido/duplicado/fora de ordem, pagamento tardio e estorno |
| 6 | Contrato do frontend | OpenAPI coerente, exemplos completos, paginação estável, erros 400/401/403/404/409 e fluxo de conta → produto → frete → checkout → acompanhamento |
| 7 | Homologação e publicação | Imagem Linux, PostgreSQL, proxy/HTTPS, restore e smoke test real aprovados no ambiente do servidor |

O frontend pode começar a ser desenhado enquanto essas etapas avançam, mas implementar suas chamadas contra os endpoints atuais de pagamento e autorização criará retrabalho. Congelar o contrato após as correções fundamentais e validar a jornada completa antes do lançamento.

Endpoints candidatos, ainda não implementados: `/api/me`, `/api/me/enderecos`, `/api/me/pedidos`, `/api/fretes/cotacoes`, `/api/checkouts`, `/api/webhooks/mercadopago` e operações administrativas explícitas. Preservar `/api` e mapear cada permissão no backend. Aprovar a migração do contrato e atualizar AGENTS.md, OpenAPI e Insomnia na mesma entrega de implementação.

## Validação e reprodução

Foram registrados 29 cenários HTTP contra Tomcat real em `127.0.0.1:18081`, profile test, H2 em memória e Java 21.0.9. Eles incluem falhas, controles positivos e verificações de contrato; não equivalem a 29 testes de regressão aprovados. O script e a captura estão em `docs/auditoria/`. A instância isolada foi encerrada após a auditoria.

O teste existente `LojaVirtualApplicationTests.contextLoads` passou com Java 21 e Byte Buddy carregado na inicialização. O `clean package` também passou, recompilando e gerando o JAR. A execução inicial no Java 22 do shell falhou no mecanismo de auto-attach do Mockito; foi um problema de execução local, não uma asserção de regra de negócio. Nenhuma cobertura adicional foi atribuída ao teste de contexto.

Para reproduzir, usar um banco H2 de teste novo, sem dados reais, na porta reservada abaixo. O script cria e altera dados fictícios, inclusive explora o comportamento atual de exclusão de endereço; não é uma suíte para CI e suas expectativas precisarão mudar quando os bugs forem corrigidos.

```sh
JAVA_HOME="$(/usr/libexec/java_home -v 21)" ./mvnw -o spring-boot:run \
  -Dspring-boot.run.profiles=test \
  -Dspring-boot.run.arguments='--server.address=127.0.0.1 --server.port=18081'
# Em outro terminal, após a aplicação iniciar:
python3 docs/auditoria/reproduzir_estado_atual.py
# Encerrar a aplicação com Ctrl+C após a reprodução.
```

O `-o` usa dependências já presentes no cache Maven; em uma máquina nova, executar sem ele. Neste ambiente, o teste foi executado com:

```sh
JAVA_HOME="$(/usr/libexec/java_home -v 21)" ./mvnw -o test \
  -DargLine=-javaagent:/Users/mac/.m2/repository/net/bytebuddy/byte-buddy-agent/1.14.19/byte-buddy-agent-1.14.19.jar
```

Não houve validação em PostgreSQL, Linux/container, sandbox Mercado Pago, APIs autenticadas dos Correios ou servidor/Hermes. Essas etapas permanecem critérios de liberação, não resultados desta revisão.

## Documentação e legado

Não houve remoção de código nesta etapa. O AGENTS.md precisa ser reconciliado durante as correções: as mensagens seguras já existem; o `Optional` de endereço já foi ajustado localmente, mas a cardinalidade continua inadequada para clientes com vários endereços; os READ_ONLY descritos não estão presentes nos DTOs; todos os GETs estão públicos na árvore local. A redundância de `setObservacao` permanece e tem prioridade menor que os bloqueadores.

Na implementação substitutiva, remover a aprovação financeira automática e o fluxo de vincular cliente arbitrário, verificar consumidores no Insomnia e documentar mudanças de contrato. Não conservar esses caminhos como fallback de produção.

As definições externas pendentes são: habilitação do contrato Correios e CEP de origem, conta/aplicação Mercado Pago e credenciais de homologação configuradas como secrets, domínio público e padrão de publicação do servidor com Hermes. Não incluir credenciais nos documentos ou na conversa.
