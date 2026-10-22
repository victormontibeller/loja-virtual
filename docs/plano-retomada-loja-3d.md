# Plano de retomada — loja de peças de impressão 3D

> **Registro histórico — 10/10/2026.** Decisões, restrições de autorização e pendências abaixo pertencem àquela passagem. O plano e os contratos atuais estão no [índice normativo](README.md); este registro não substitui instruções posteriores do usuário.

Data da passagem: 10/10/2026. Project de continuidade: **loja-virtual**.

## Objetivo e decisões vigentes

Retomar `victormontibeller/loja-virtual` para vender peças de impressão 3D **a pronta entrega e sob encomenda desde o MVP**. Aproveitar o backend Java/Spring Boot e o frontend Angular já iniciado na pasta irmã `loja-virtual-web`. O destino futuro é um servidor Linux, com documentação para continuidade pelo Hermes.

Esta entrega transfere contexto e organiza o trabalho. A autorização desta rodada cobre somente documentação no repositório: não autoriza implementação, instalação de dependências, commit, push, deploy, conexão ao Linux nem contato com Hermes. Nenhuma dessas ações foi realizada.

A [revisão de 08/10/2026](revisao-backend-2026-10-08.md) permanece como evidência histórica. Seu recorte de apenas peças prontas, adiando encomendas, foi substituído pela decisão atual de incluir os dois modos. Mercado Pago e Correios aparecem naquela revisão, mas **gateway e solução de frete continuam pendentes de confirmação nesta retomada**. Este documento não escolhe fornecedores.

## Fontes e limites da verificação

- Foram lidos `AGENTS.md`, `.github/copilot-instructions.md` e a documentação histórica existente. Não há `.agents/skills` neste checkout.
- A inspeção anterior foi somente leitura. Nesta passagem, foram reconferidos o estado Git, configurações relevantes, segurança, serviços de autenticação/pedido/pagamento, mappers de cliente/endereço e a referência de configuração Angular.
- Não foram executados build, testes, instalação, chamadas à API, consulta a provedores ou acesso remoto nesta passagem. As verificações de código são estáticas; não comprovam comportamento em execução.
- A auditoria histórica registra **29 cenários HTTP, incluindo defeitos e controles positivos**, além de teste de contexto e build naquela data. Isso não representa 29 novos testes aprovados nem validação do estado atual. Evidências: [resultados](auditoria/resultados-2026-10-08.json) e [script de reprodução](auditoria/reproduzir_estado_atual.py).
- O script histórico cria e altera dados fictícios e reproduz falhas. Não executá-lo contra dados reais; suas expectativas precisarão ser revistas após as correções.
- Não há validação desta passagem em PostgreSQL, ambiente Linux, gateway, frete ou Hermes. Suporte das versões e vulnerabilidades de dependências precisam ser avaliados na implementação; não houve auditoria atual de CVEs.

## Estado preservado do workspace

| Item | Situação observada |
| --- | --- |
| Backend | `/Users/mac/Library/CloudStorage/OneDrive-Personal/Projetos/loja-virtual` |
| Remote | `https://github.com/victormontibeller/loja-virtual.git` |
| Base recebida | Branch `master`, HEAD `05a31b494b856855d8345069f159ac3868994516` |
| Referência remota local | HEAD e `origin/master` local apontam para o mesmo commit; não houve fetch, portanto não se afirma sincronização com o GitHub atual |
| Alterações preexistentes | `SecurityConfig.java`, `EnderecoRepository.java`, `insomnia/README.md` e `insomnia/loja-virtual-insomnia.json`; os arquivos Insomnia aparecem como `AM` (adição no index e modificação no workspace) |
| Não rastreados preexistentes | `.ai/` e `docs/`, incluindo a auditoria histórica |
| Frontend | Pasta irmã `../loja-virtual-web`; nenhum Git próprio foi identificado na inspeção anterior |

Não descartar, restaurar ou incluir automaticamente essas alterações em uma futura entrega. Antes de implementar, revisar seu conteúdo e separar o que pertence ao trabalho novo. O novo plano não substitui os arquivos existentes.

## Diagnóstico técnico

### Base aproveitável

O backend declara Java 21, Spring Boot 3.3.4 e Maven Wrapper 3.9.11. Usa Spring Web, JPA, Validation, Security, JJWT, Lombok e OpenAPI. Mantém camadas `controller → service → repository → model`, com DTOs e mappers explícitos. A API usa o prefixo `/api`.

Existem CRUDs de clientes, endereços, famílias e produtos; pedidos com itens, status e cancelamento; pagamentos locais; registro e login JWT. O preço dos itens vem do produto no backend, regra que deve ser preservada. DTOs de entrada não devem controlar preço, total, status, datas ou identificadores gerados.

O profile `dev` usa H2 em memória; há profiles `test` e `prod`, este com PostgreSQL. Produção ainda usa `spring.jpa.hibernate.ddl-auto=update`, sem migrações versionadas identificadas. H2 não comprova semântica de concorrência ou compatibilidade do PostgreSQL.

A inspeção anterior encontrou Java 21 instalado no Mac, mas seleção divergente de Java 22/26 nos comandos Java/Maven. Antes de testar, selecionar explicitamente o JDK 21 e conferir a versão efetiva do Maven. Não tratar sucesso histórico como validação do ambiente atual.

O frontend Angular possui telas administrativas iniciadas. A inspeção anterior registrou Angular 21.2.9, Material 21.2.7 e TypeScript 5.9.3; o `package.json` usa intervalos de versões, portanto conferir o lockfile e o ambiente efetivo antes de reproduzir. `angular.json` referencia `tsconfig.app.json`, ausente também nesta reconferência. A compilação do frontend ainda precisa ser validada; não há motivo estabelecido para trocar de framework ou recomeçar a interface.

### Bloqueadores antes de disponibilizar a loja

| Área | Evidência e consequência | Direção de correção |
| --- | --- | --- |
| Autorização | `SecurityConfig` local libera todos os GETs; os demais métodos, exceto DELETE, exigem apenas autenticação | Catálogo público explicitamente limitado; dados pessoais e pedidos protegidos por titularidade; operações administrativas por papel |
| Cadastro | `AuthService.register` aceita `clienteId` existente sem comprovar titularidade | Criar identidade/cliente próprio de forma segura; vínculo com cadastro legado exige verificação específica |
| Pedido | `PedidoService.criarPedido` resolve IDs, sem verificar titularidade do endereço ou disponibilidade do produto | Derivar comprador da identidade autenticada e validar endereço próprio, ativo e produto vendável |
| Pagamento | `PagamentoService` aprova e estorna apenas no banco, sem gateway | Aprovação e devolução dependentes de confirmação financeira verificável; bloquear o caminho local como confirmação de produção |
| Estados | Cancelamento ignora `validarTransicaoStatus`; pagamento força estados do pedido | Aplicar invariantes em todos os caminhos, proteger estados terminais e definir pagamento tardio |
| Endereços | `ClienteMapper.updateEntity` limpa a coleção com `orphanRemoval`; `EnderecoMapper.toEntity` copia ID recebido | Atualizações explícitas sem apagar endereços por omissão; criação não pode sobrescrever endereço existente |
| Histórico | Pedido aponta para endereço mutável | Guardar cópia imutável dos dados de entrega e das condições comerciais da compra |
| Concorrência | Checagens locais de existência e estado não asseguram idempotência ou exclusão concorrente | Restrições persistentes, estratégia transacional e testes concorrentes em PostgreSQL |
| Domínio 3D | Estoque, variantes, imagens, capacidade, fila de produção e prazos não estão implementados | Modelar os dois modos de atendimento e sua participação no mesmo checkout |

Há divergências entre instruções e código: os GETs estão públicos apesar do texto das instruções; as mensagens fixas de erro já aparecem no `GlobalExceptionHandler`, embora o AGENTS descreva essa correção como pendente. Preservar mensagens seguras e reconciliar documentação durante a implementação. A auditoria também aponta lacunas de READ_ONLY, rejeição de campos desconhecidos, validação de itens nulos e respostas de autenticação; acrescentar regressões focadas antes de considerar esses contratos resolvidos.

## Escopo funcional do MVP

| Frente | Entrega mínima proposta |
| --- | --- |
| Catálogo público | Produtos ativos, fotos, descrição, material, cor, dimensões, acabamento, cuidados, preço e opções vendáveis |
| Pronta entrega | Saldo por variante/SKU, reserva atômica, expiração/liberação da reserva e baixa única; quantidade disponível claramente exibida |
| Sob encomenda | Opções aceitas, preço ou orçamento confirmado, prazo de produção e capacidade de atendimento; fila e acompanhamento administrativo |
| Pedido misto | Itens prontos e encomendados identificados por linha; política explícita de reserva, produção, prazo, frete e expedição |
| Conta | Cadastro e login seguros, perfil, endereços próprios, recuperação de acesso e consulta dos próprios pedidos |
| Checkout | Revisão das especificações, endereço, frete, prazo total, valores calculados pelo servidor e pagamento verificável |
| Administração | Catálogo, estoque, fila de produção, pedidos, expedição, rastreamento, cancelamento e reembolso com histórico |

Para encomendas, a proposta inicial é atender peças e opções de catálogo. Personalização livre, envio de STL e orçamento de projetos inéditos exigem definição adicional; não são considerados requisitos já decididos. Caso orçamento seja necessário, o comprador deve aprovar especificações, preço e prazo antes da cobrança. Não retirar encomendas do MVP por falta dessa definição: delimitar primeiro quais encomendas serão aceitas.

Não se assume integração automática com impressoras, controle de hardware, marketplace, fidelidade ou cupons. Qualquer ampliação deve ser discutida após os fluxos essenciais.

## Etapas e critérios de aceite

### 1. Segurança e integridade de pedidos e endereços

Definir e implementar matriz de acesso para anônimo, comprador e administrador. Corrigir vínculo de conta/cliente, aplicar titularidade nas consultas e escritas e impedir que o comprador confirme pagamento ou execute expedição. Corrigir atualização/criação de endereços, introduzir snapshots do pedido e validar transições em todos os caminhos, inclusive cancelamento e pagamentos.

Preservar as convenções do repositório: DTOs record, validação Jakarta, campos calculados READ_ONLY no JSON e OpenAPI, serviços transacionais, mappers sem repositórios e respostas seguras em PT-BR. Mudanças deliberadas no contrato, como listas vazias, precisam ser documentadas junto das instruções; não adotá-las silenciosamente.

**Aceite:** testes de serviço e integração/controller demonstram que anônimo não acessa dados privados; usuário A não lê nem altera recursos de B; USER não altera catálogo nem força estado financeiro/expedição; cadastro não reivindica cliente alheio; POST de endereço não sobrescreve IDs; atualizar perfil não apaga endereços omitidos; alterações cadastrais não mudam entrega histórica; preços vêm do servidor; transições inválidas não alteram o banco. Registrar versões, comando e resultado da suíte, sem confundir teste de contexto com cobertura de regras.

### 2. Produtos 3D, estoque, produção e pedidos mistos

Modelar SKU/variante, imagens e especificações, modo de atendimento por item, saldo/reserva e trabalho de produção. Distinguir disponibilidade física de capacidade produtiva. Definir quando reservar estoque/capacidade, quando iniciar produção e como tratar falha, retrabalho, expiração e cancelamento. Registrar condições aceitas pelo comprador no pedido.

Introduzir migrações versionadas junto das alterações de esquema e uma estratégia de baseline para o banco existente; não adiar essa base até o deploy. Preservar a máquina de estados atual até haver desenho explícito de sua evolução. Estados financeiro, de produção e de entrega devem ter responsabilidades claras.

**Aceite:** duas compras concorrentes da última unidade não vendem estoque inexistente; repetição da mesma operação não duplica reserva ou baixa; encomenda tem especificações, prazo e capacidade confirmados; fila permite identificar e atualizar o trabalho de cada item; um pedido misto conserva ambos os modos e apresenta frete/prazo coerentes com a política escolhida. Testar cancelamento e liberação sem efeitos duplicados, usando PostgreSQL para os cenários concorrentes.

### 3. Checkout, pagamento verificável, frete e Angular público

Selecionar provedores após as decisões pendentes. Isolar integrações em interfaces pequenas, sem expor SDKs nos DTOs. Persistir tentativas de pagamento e referências idempotentes; confirmar autenticidade do evento e consultar o provedor quando exigido pelo contrato. Conferir valor, moeda, recebedor, ambiente e referência do pedido. URL de retorno do navegador não comprova pagamento.

Definir cotação com validade, origem, dimensões/peso embalados, serviço e prazo de transporte. Somar produção/preparação conforme a política comercial, sem confundir prazo de impressão com prazo de entrega. Falha na cotação não pode virar frete grátis implícito.

Inventariar o Angular existente, recuperar a configuração ausente e esclarecer seu versionamento antes de modificar. Reaproveitar componentes e telas administrativas; acrescentar catálogo, detalhe, carrinho, checkout e acompanhamento público/autenticado. Guards ajudam a interface, mas a autorização efetiva permanece no backend. Alinhar OpenAPI, exemplos e Insomnia após estabilizar os contratos.

**Aceite:** jornada completa para pronta entrega, encomenda e pedido misto; compilação e testes relevantes do Angular; preço/prazo final explícitos; repetição do checkout sem pedidos/cobranças duplicados; aprovação, recusa, abandono, timeout, webhook inválido/duplicado/fora de ordem, pagamento tardio e reembolso verificados no ambiente de homologação do gateway escolhido. Cotação expirada ou incompatível é recusada/recalculada. Falhas de integração ficam recuperáveis e visíveis à administração.

### 4. Homologação Linux e preparação operacional

Após autorização específica para acessar o ambiente, inventariar distribuição, CPU/RAM/disco, arquitetura, runtime Java, PostgreSQL, rede, domínio, proxy, serviços existentes e permissões. Não assumir Docker, Compose, Kubernetes ou topologia do Hermes. Definir build reproduzível, versão identificável e execução com usuário sem privilégios.

Preparar HTTPS e renovação de certificados, domínio do webhook, CORS de produção, regras de rede e health/readiness com detalhes restritos. Usar secrets externos ao Git para `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` e credenciais dos provedores; validar os requisitos de `JWT_EXPIRATION`. Separar teste e produção e documentar rotação, sem incluir valores reais.

Substituir `ddl-auto=update` por validação de esquema após adotar migrações. Definir armazenamento persistente de banco e imagens, backups com retenção, restauração testada e metas de perda de dados/tempo de recuperação. Registrar logs com correlação sem senhas, tokens ou dados pessoais desnecessários, além de alertas para falhas, pagamentos pendentes e fila parada. Avaliar dependências e versões suportadas antes da liberação.

**Aceite:** aplicação e frontend homologados no Linux com PostgreSQL, HTTPS e integrações de teste; migração ensaiada; backup restaurado em ambiente isolado com verificação dos dados; smoke test das três jornadas; reinício sem perda de pedidos/reservas/fila; logs úteis e sem segredos; rollback de aplicação ensaiado com compatibilidade de esquema explicitada. Reverter binário não equivale a reverter banco. Deploy de produção permanece uma ação futura com autorização própria.

### 5. Documentação operacional para Hermes

Entregar um runbook baseado no ambiente efetivamente homologado: localização e versão dos artefatos; pré-requisitos; variáveis por nome; obtenção segura de credenciais; comandos validados de build, teste, migração, início/parada e verificação; release e rollback; backup/restore; diagnóstico de logs; conciliação de pagamentos; expiração de reservas; falhas/retrabalho na produção; expedição e tratamento de incidentes.

Registrar responsáveis e limites de atuação: Hermes executa procedimentos autorizados; confirmação financeira, estoque e transições dependem de regras determinísticas do backend. Acesso e forma de entrega ao Hermes precisam ser definidos, sem transmitir segredos pela documentação.

**Aceite:** outra pessoa consegue executar o procedimento em homologação e localizar evidências de sucesso/falha, com caminhos e comandos reais, sem depender da conversa original. Entrega efetiva ao Hermes somente após autorização e canal definidos; nenhum contato foi feito nesta passagem.

## Decisões pendentes

| Decisão | Informação necessária | Antes de |
| --- | --- | --- |
| Gateway e meios de pagamento | Provedor, conta habilitada, ambiente de homologação, modalidades, taxas e processo de reembolso | Integração financeira da etapa 3 |
| Frete | CEP de origem, serviços/contrato ou intermediador, regiões atendidas, retirada, embalagem e rastreamento | Cotação e checkout da etapa 3 |
| Política de pedidos mistos | Envio único após produção ou remessas separadas; cobrança de frete, reservas, cancelamento parcial e comunicação de prazo | Modelagem da etapa 2 |
| Encomendas aceitas | Opções de catálogo, personalizações, necessidade de orçamento, aprovação e momento de cobrança | Modelagem da etapa 2 |
| Capacidade real de produção | Impressoras disponíveis, horas úteis, materiais, tempos por peça, perdas, retrabalho e margem de prazo | Promessa de prazo/capacidade da etapa 2 |
| Frontend | Recuperação do `tsconfig.app.json`, situação de arquivos existentes e estratégia de repositório/versionamento | Alteração e integração do Angular |
| Linux e domínio | Host, distribuição, recursos, acesso autorizado, DNS, proxy, persistência e serviços já instalados | Etapa 4 |
| Operação e Hermes | Canal de continuidade, identidade/permissões, responsáveis, metas de recuperação e limites de execução | Etapas 4 e 5 |

## Próximo passo nesta conversa do Project

Discutir o primeiro lote de implementação da etapa 1: **matriz de autorização, vínculo seguro de conta/cliente e proteção de titularidade de clientes, endereços, pedidos e pagamentos**, acompanhado de testes com anônimo, comprador A, comprador B e administrador. Esse lote pode avançar sem escolher gateway ou frete.

Ao autorizar a implementação, começar revisando as alterações locais de `SecurityConfig` e `EnderecoRepository`, selecionar Java 21, executar a suíte existente como baseline e escrever os testes focados das falhas de autorização. Em seguida, implementar a matriz e os controles nos serviços, sem expor o pagamento local como prova financeira. O lote seguinte cobre preservação de endereços, snapshots e invariantes de estado, ainda dentro da etapa 1.

A implementação não foi iniciada por esta passagem. As decisões da tabela devem ser resolvidas conforme suas dependências; nenhuma precisa ser inventada para iniciar a discussão de segurança aqui no Project.
