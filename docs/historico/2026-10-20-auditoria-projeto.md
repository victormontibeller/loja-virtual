# Auditoria do projeto — 20/10/2026

> Registro do estado anterior às correções. Os oito achados foram tratados na [entrega subsequente de 20/10/2026](2026-10-20-correcao-auditoria.md), com regressões e nova validação. As reproduções e conclusões abaixo foram preservadas como histórico.

## Escopo e conclusão

Revisão do backend e do frontend atuais para segurança, integridade, desempenho, usabilidade, documentação e resíduos fora de `legacy/`. Base Git do backend: `05a31b4`, com alterações locais extensas anteriores à auditoria. O frontend permanece na pasta irmã `loja-virtual-web`, sem repositório Git próprio. O estado inicial foi registrado antes das edições; o [manifesto desta auditoria](../evidencias/auditoria-2026-10-20/alteracoes.json) distingue suas mudanças.

**Dois riscos de integridade precisam de correção antes de uma publicação: restauração acidental de estoque vendido e perda da identidade da tentativa de compra ao recarregar.** Há outros seis achados de desempenho, integridade cadastral e usabilidade. Os cenários abaixo foram reproduzidos, exceto a divergência textual A08, verificada diretamente nos templates. A aprovação da suíte existente não cobre esses defeitos.

Nesta revisão foram removidos resíduos comprovadamente sem consumidores e corrigidos os metadados/documentação OpenAPI. As regras de compra, estoque, identidade e autenticação não foram modificadas. Não houve commit, push, publicação, migração de dados nem alteração de `legacy/`.

## Achados ainda abertos

### A01 — P1 — Editar produto pode restaurar estoque já vendido

- **Local:** [CatalogoService.java](../../backend/src/main/java/com/loja/virtual/service/CatalogoService.java), linhas 129–148; [formulário de produto](../../frontend/src/app/features/catalogo/produtos/produto-form-dialog.component.ts), linhas 220–227.
- **Reprodução PostgreSQL:** carregar o formulário com saldo 1; outro comprador adquire e paga a unidade, reduzindo o saldo a 0; salvar o formulário antigo alterando apenas o nome. O payload inclui o estoque antigo e o serviço grava novamente 1. Resultado observado: `1 → 0 → 1`.
- **Impacto:** disponibiliza uma peça já vendida. Os locks protegem a execução da transação, mas não detectam que o formulário foi lido antes da venda; `@Version` na entidade também não resolve essa janela sem precondição do cliente.
- **Correção proposta:** separar a edição descritiva dos ajustes de estoque; ajustes devem ter precondição de versão/saldo ou representar movimentos auditáveis. Se mantido PUT agregado, rejeitar edição obsoleta com 409 e obrigar recarga. Alterações contratuais devem atualizar DTOs, OpenAPI, Insomnia e tipos Angular juntos.
- **Evidência:** `probeEdicaoAntigaRestauraEstoqueVendido` na [reprodução Java](../evidencias/auditoria-2026-10-20/reproducoes/AuditoriaIntegridadeTest.java).

### A02 — P1 — Recarga perde a recuperação idempotente da compra

- **Local:** [checkout.ts](../../frontend/src/app/features/checkout/checkout.ts), linhas 290–295, 317–342 e 382–384.
- **Reprodução Angular:** finalizar e receber 503; destruir/recriar o componente mantendo `sessionStorage`; a chave salva existe, mas endereço/cotação não são restaurados. `tentativaAnterior()` retorna `null`; recalcular remove a tentativa e finalizar gera outra chave para os mesmos itens/endereço.
- **Impacto:** quando a API já reservou o primeiro pedido antes de perder a resposta do provedor ou da rede, repetir a compra pode criar outro pedido/reserva. O backend mantém idempotência para a mesma chave; o cliente deixa de reenviá-la. A reprodução confirma a chave nova; não foi executada cobrança real nem se afirma pagamento duplicado automático.
- **Correção proposta:** persistir e restaurar o comando completo com a chave, associado ao comprador; oferecer retomada explícita antes de criar outra tentativa. Não exigir uma nova cotação para consultar a tentativa já enviada. Garantir regressões para recarga, retorno à rota e troca de conta.
- **Evidência:** [patch do probe](../evidencias/auditoria-2026-10-20/reproducoes/frontend/checkout-probe.patch) e [log](../evidencias/auditoria-2026-10-20/reproducoes/frontend/checkout.log).

### A03 — P2 — Quantidade de consultas SQL cresce por produto e pedido

- **Local:** [CatalogoService.java](../../backend/src/main/java/com/loja/virtual/service/CatalogoService.java), linhas 47–51; [LojaMapper.java](../../backend/src/main/java/com/loja/virtual/mapper/LojaMapper.java), método `produto`; [PedidoService.java](../../backend/src/main/java/com/loja/virtual/service/PedidoService.java), linhas 49–62.
- **Reprodução:** Hibernate Statistics em PostgreSQL 18, com 21 registros exclusivos, sem reutilizar o contexto de persistência entre leituras. Catálogo: **5 comandos SQL para 1 produto, 43 para 20**. Pedidos pendentes: **5 para 1 pedido, 62 para 20**. O catálogo acessa família/imagens/SKUs lazy; cada pedido busca tentativa, histórico e itens.
- **Impacto:** mais viagens ao banco e maior uso de conexões conforme cresce a página. Estas contagens demonstram N+1; não são medição de capacidade de produção ou latência sob carga.
- **Correção proposta:** paginar IDs primeiro e carregar dados necessários em lote, com projeções adequadas para a lista e consultas de associações por conjunto de IDs. Evitar `join fetch` de múltiplas coleções diretamente na paginação. Fixar orçamento de queries em regressão focada.
- **Evidência:** `probeConsultasCatalogoCrescemPorProduto` e `probeConsultasPedidosCrescemPorPedido` na [reprodução Java](../evidencias/auditoria-2026-10-20/reproducoes/AuditoriaIntegridadeTest.java).

### A04 — P2 — Imagem aceita de 1,68 MiB vira arquivo público de 34,5 MiB

- **Local:** [MediaService.java](../../backend/src/main/java/com/loja/virtual/service/MediaService.java), linhas 32–39 e 49–54; [MediaController.java](../../backend/src/main/java/com/loja/virtual/controller/MediaController.java), método de leitura.
- **Reprodução:** JPEG sintético válido de 4000 × 4000, **1.763.283 bytes**, foi reencodado em PNG de **36.223.093 bytes**, expansão de **20,5×**. O limite de 5 MiB protege a entrada; não existe limite equivalente da saída nem derivada reduzida para o catálogo. `Files.readAllBytes` materializa todo o arquivo a cada atendimento pelo servidor.
- **Impacto:** consumo de memória, armazenamento e banda; carregamento pesado em celular. O upload continua restrito ao ADMIN: não foi demonstrado upload anônimo ou bypass de formato.
- **Correção proposta:** preservar a reencodificação segura, dimensionar derivadas para vitrine/detalhe, limitar tamanho de saída e servir por `Resource`/streaming. Evitar forçar fotos em PNG quando outro formato seguro é mais adequado. Se mudar extensão/contrato, atualizar validações e consumidores em conjunto.
- **Evidência:** [probe de mídia](../evidencias/auditoria-2026-10-20/reproducoes/MediaAuditProbe.java) e [resultado](../evidencias/auditoria-2026-10-20/media.log).

### A05 — P2 — Mesmo CPF pode ocupar duas contas com máscaras diferentes

- **Local:** [ContaService.java](../../backend/src/main/java/com/loja/virtual/service/ContaService.java), linha 37; [PerfilInput.java](../../backend/src/main/java/com/loja/virtual/dto/PerfilInput.java), campo `cpf`; [V1](../../backend/src/main/resources/db/migration/V1__loja_3d.sql), constraint textual do cliente.
- **Reprodução HTTP:** duas contas aceitaram o mesmo CPF sintético válido, uma com 11 dígitos e outra com pontuação. `@CPF` aceita ambos; a persistência não normaliza e `UNIQUE` compara strings distintas. A interface atual restringe dígitos, mas a API pode ser chamada diretamente.
- **Impacto:** rompe a unicidade de identidade expressa no esquema. Não representa acesso a conta alheia nem promoção de privilégios.
- **Correção proposta:** armazenar representação canônica de 11 dígitos, normalizar antes da persistência e tratar colisões de dados existentes com migração deliberada. Validar unicidade também sob requisições concorrentes.
- **Evidência:** `documentaCpfDuplicadoComMascarasDiferentes` na [reprodução HTTP](../evidencias/auditoria-2026-10-20/reproducoes/AuditoriaSegurancaTest.java).

### A06 — P2 — Cancelar diálogo não interrompe uma gravação já enviada

- **Local:** [produto-form-dialog.component.ts](../../frontend/src/app/features/catalogo/produtos/produto-form-dialog.component.ts), linhas 125 e 220–229; [admin.ts](../../frontend/src/app/features/admin/admin.ts), linhas 238–241.
- **Reprodução:** salvar produto, fechar o diálogo durante PUT pendente, depois responder sucesso. `afterClosed` emite `undefined`; a requisição não é cancelada e o sucesso tardio não comunica atualização ao consumidor. A lista administrativa continua mostrando os dados anteriores.
- **Impacto:** o usuário interpreta o fechamento como cancelamento, embora a mudança possa ter sido persistida; incentiva repetição e decisões sobre dados desatualizados. Cancelar a conexão HTTP por si só também não garante desfazer uma transação já executada.
- **Correção proposta:** impedir Cancelar/Escape/backdrop durante gravação e informar o estado; liberar fechamento quando houver erro e atualizar a lista após sucesso.
- **Evidência:** [probe com MatDialog real](../evidencias/auditoria-2026-10-20/reproducoes/frontend/admin.audit.spec.ts) e [log](../evidencias/auditoria-2026-10-20/reproducoes/frontend/admin.log).

### A07 — P2 — Senha Unicode válida no formulário falha no servidor

- **Local:** [RegisterDTO.java](../../backend/src/main/java/com/loja/virtual/dto/RegisterDTO.java), campo `password`; [AuthService.java](../../backend/src/main/java/com/loja/virtual/service/AuthService.java), linha 36; [conta.ts](../../frontend/src/app/features/conta/conta.ts), linhas 55–59.
- **Reprodução:** senha de 40 letras acentuadas, com 80 bytes UTF-8, passa por `@Size(max=72)` e pelo contrato de 10–72 caracteres exibido na tela. BCrypt rejeita acima de 72 bytes; a API responde 400 `INVALIDO` sem explicar esse limite.
- **Impacto:** comprador não consegue cadastrar uma senha aparentemente válida. Não foi demonstrada redução de força criptográfica nem acesso indevido.
- **Correção proposta:** alinhar limite, validação e mensagem ao encoder ou planejar uma mudança deliberada de política/algoritmo com migração e compatibilidade. Não truncar senhas silenciosamente.
- **Evidência:** `documentaSenhaUnicodeValidaNoDtoMasRejeitadaPeloEncoder` na [reprodução HTTP](../evidencias/auditoria-2026-10-20/reproducoes/AuditoriaSegurancaTest.java).

### A08 — P3 — Ajuda aponta para prazo que não aparece no pedido

- **Local:** [ajuda.ts](../../frontend/src/app/features/ajuda/ajuda.ts), linhas 60–61; [pedidos.ts](../../frontend/src/app/features/pedidos/pedidos.ts), template de detalhe.
- **Evidência:** ajuda orienta conferir o prazo da reserva no pedido, mas o template não apresenta `expiraEm`, embora o contrato o forneça. O texto também fixa 30 minutos, enquanto `RESERVA_MINUTOS` admite configuração de 1–60.
- **Impacto/correção:** usuário não encontra a informação indicada. Exibir a expiração real e o estado de reserva correspondente; evitar prometer duração fixa incompatível com a configuração.

## Documentação corrigida nesta auditoria

O snapshot OpenAPI anterior documentava `p` como objeto Pageable obrigatório e usava o schema de sucesso em respostas de erro. Por exemplo, 401/403 poderiam aparecer como `PedidoView`/`PaginaProdutoView`; `ErrorResponse` não constava dos schemas.

Foram adicionados `@ParameterObject` nos cinco parâmetros paginados e uma configuração compartilhada de erros em [OpenApiConfig.java](../../backend/src/main/java/com/loja/virtual/config/OpenApiConfig.java). As anotações repetidas dos controllers foram substituídas por esse gerador. O [OpenApiContratoTest](../../backend/src/test/java/com/loja/virtual/OpenApiContratoTest.java) confere `page/size/sort`, envelope de erros e sua correspondência com um 401 real. O snapshot foi regenerado: cinco operações paginadas e 38 operações com o envelope comum.

[06_API](../06_API.md) e [08_TESTES](../08_TESTES.md) passaram a conter a reprodução do snapshot; o exemplo de `path` foi alinhado ao valor `uri=/api/...` efetivamente emitido. Nenhuma estrutura REST foi alterada, portanto não houve mudança nos tipos Angular ou no Insomnia. Os guias normativos e ADRs foram conferidos, incluindo links, portas, bancos separados e pendências de homologação. O histórico de validações anteriores foi preservado como histórico, sem substituir a evidência desta revisão.

## Remoções e preservações

| Removido | Verificação de ausência de consumidores / substituto |
| --- | --- |
| `JwtService.extractRole` | Não havia chamadas; filtro carrega papéis do usuário no banco |
| `ClienteRepository.findByCpfCnpj` | Sem consumidores; não é a constraint de unicidade nem sua validação |
| `FamiliaRepository.findByCodigo` | Sem consumidores em aplicação/testes/scripts |
| `UsuarioRepository.findByClienteId` | Sem consumidores; acesso atual parte do usuário autenticado |
| `HELP.md` | Arquivo local gerado, ignorado no Git, com referências antigas ao Boot 3.5.4; README/docs canônicos o substituem |
| `src/environments/environment.prod.ts` | Nenhum import/replacement; build usa `environment.production.ts` |
| Anotações duplicadas de erros nos controllers | Substituídas pela configuração OpenAPI compartilhada |

Não removidos: `Status`, `TipoEndereco`, `EntityDuplicatedException` e demais classes com consumidores. Campos persistidos antigos, como hierarquia de famílias, não foram classificados como remoção segura só por ausência de tela: fazem parte do esquema/dados e exigem decisão e migration. Serviços compartilhados de sessão, carrinho, API e famílias, os diálogos Material e as classes de teste ficam ativos. `legacy/`, backups anteriores e alterações preexistentes foram preservados.

## Práticas de programação e Java

Há boa separação controller/service/repository, DTOs record separados, `BigDecimal` monetário, consultas com escopo de propriedade, limites de paginação, `HttpClient` com timeouts, locks em ordem e HTTP externo fora das transações de negócio. No frontend, componentes por funcionalidade, lazy loading, cancelamento de consultas e estado compartilhado das famílias estão presentes.

Ainda há oportunidades concretas: eliminar os N+1 e a edição obsoleta; substituir estados financeiros/produção/entrega espalhados como strings por tipos explícitos em uma mudança contratual planejada; centralizar relógio e serialização de snapshots; usar template transacional somente leitura em `CotacaoService.contexto`; instrumentar falhas dos jobs com códigos seguros e métricas. Limitação de tentativas em login/cadastro não foi encontrada na aplicação; não foi possível confirmar uma proteção equivalente no proxy. Estes últimos itens são recomendações, não vulnerabilidades exploradas nesta revisão.

O baseline continua Java 21, conforme `AGENTS.md`. A [matriz oficial do Spring Boot 4.1.1](https://docs.spring.io/spring-boot/system-requirements.html), consultada em 20/10/2026, declara compatibilidade até Java 26. O [roadmap oficial Java](https://www.oracle.com/java/technologies/java-se-support-roadmap.html) lista Java 25 como LTS e Java 27 como não LTS. Uma evolução deliberada para Java 25 LTS é candidata; não é seguro interpretar “mais moderno” como migração automática para 27 fora da matriz atual. Não houve upgrade de runtime/dependências nesta auditoria.

A execução usou o Java Microsoft 21.0.9 instalado; isso não é atestado de atualização de patches. Antes de produção, validar a atualização suportada do fornecedor, dependências, bytecode e imagem Linux. A suíte emite aviso de autoanexação do agente Mockito/Byte Buddy; ao evoluir o JDK, configurar o agente de teste explicitamente conforme a ferramenta, sem apenas ocultar o aviso.

## Validações e limitações

- Cinco probes Java em PostgreSQL exclusivo confirmaram CPF, senha Unicode, estoque obsoleto e as duas contagens de consultas. Eles afirmam o comportamento defeituoso observado e foram retirados da suíte de aceite; suas fontes estão preservadas como evidência histórica.
- Dois probes Angular isolados confirmaram recuperação perdida e fechamento durante gravação. Usam `HttpTestingController`, sem banco nem credenciais externas.
- Probe Java de mídia confirmou a expansão com imagem sintética em diretório temporário.
- `./mvnw clean package`: **27 testes passaram**, incluindo o novo contrato OpenAPI; JAR gerado.
- `npm test -- --watch=false`: **26 testes passaram**; `npm run build` passou, sem avisos de tamanho.
- Playwright: **18 testes passaram** em desktop/celular; resultado final registrado em [resultados.json](../evidencias/auditoria-2026-10-20/resultados.json). Uma primeira tentativa encontrou a API de fixture indisponível após recompilação; o processo foi reiniciado antes de repetir a execução.
- Banco dos probes e testes Java: `loja_audit_20261020`, PostgreSQL 18.4 na porta 15435. Testes de navegador usam a fixture isolada `loja_design_e2e`, API 8082 e frontend 4201. Nenhum banco normal foi apagado ou reinicializado.

[Logs, fontes e instruções de reprodução](../evidencias/auditoria-2026-10-20/README.md). Não foram executados pagamentos reais, homologação Mercado Pago/Correios, carga de produção, scanner completo de dependências, revisão do proxy nem execução Linux/Hermes. A revisão não certifica ausência de vulnerabilidades. As falhas documentadas permanecem abertas apesar da suíte de aceite verde.
