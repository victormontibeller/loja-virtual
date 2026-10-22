# Correção dos oito achados — 20/10/2026

## Escopo e preservação

Correções A01–A08 da [auditoria anterior](2026-10-20-auditoria-projeto.md), iniciando pelos dois P1. Backend na base Git `05a31b4`, com alterações locais extensas preexistentes; frontend na pasta irmã, sem Git próprio. Esta entrega não atribui a si todo o diff em relação ao HEAD.

Antes de editar, foram guardados status Git, patch, arquivo de fontes e hashes em `/private/tmp/loja3d-fixes-20261020/`. Esse caminho é evidência temporária desta sessão, não configuração da aplicação. O manifesto de entrega e os resultados resumidos ficam em [evidências](../evidencias/correcoes-2026-10-20/validacao.json). Os 38 arquivos de `legacy/` presentes no manifesto inicial mantiveram seus hashes. Não houve commit, push ou publicação.

## Achados resolvidos

| Achado | Correção | Regressão e resultado |
| --- | --- | --- |
| A01 · P1 · Edição restaura estoque vendido | Versão de produto e SKU exigida na edição; ajuste de estoque exige versão do SKU. Locks ordenados e flush antes de devolver novas versões; formulário obsoleto recebe 409 e exige recarga. V4 acrescenta versão ao produto sem alterar estoque. | `CatalogoConcorrenciaTest`: venda anterior, dois editores, pagamento concorrente à edição, ausência/conflito de versão HTTP e versão devolvida. Navegador mantém o formulário aberto, altera saldo pela API e comprova conflito antes de recarregar. |
| A02 · P1 · Recarga abandona chave idempotente | Serviço compartilhado guarda comprador, comando completo e chave antes do POST. Retomada independe dos campos/carrinho/cotação atuais e preserva resultado incerto; recusas comprovadamente anteriores à reserva liberam correção. | `CheckoutRetomadaTest` repete após cotação expirada/endereço removido e após pagamento, sem outro pedido/reserva. Angular cobre recarga, retorno, troca de conta, erro de armazenamento, respostas atrasadas e recusas. Playwright cria na API, perde a resposta, recarrega e comprova mesmos corpo, chave e pedido. |
| A03 · P2 · N+1 | Paginação antes dos carregamentos por IDs, uma coleção por fetch e desempate por ID. Pedidos carregam itens, tentativas e histórico em lotes limitados à página autorizada. | `ListagensQueryTest`: catálogo **4 SQLs**, pedidos **5 SQLs**, tanto para 1 quanto para 20 itens. Inclui página vazia, associações, paginação sem repetição e isolamento de outro comprador. |
| A04 · P2 · Expansão de imagens | PNG reencodado e dimensionado: detalhe até 1200 px/5 MiB, miniatura até 480 px/1 MiB; sem corte/ampliação e com alpha preservado. Resource/streaming, ETag/304, escrita atômica e processamento limitado. Originais antigos preservados com derivados sob demanda. | Nove testes de mídia: JPEG grande, transparência, imagem pequena, cache antigo, requisições concorrentes, streaming/304, symlink/traversal e entradas inválidas. Cards/galeria usam miniaturas. |
| A05 · P2 · CPF duplicado por máscara | Validação seguida de representação canônica; UNIQUE arbitra concorrência. V5 valida dados antes de normalizar, preserva IDs/contas e recusa colisões/inválidos sem PII ou mudanças parciais. Logger JDBC que imprime parâmetros desativado; diagnóstico seguro mantido. | HTTP com máscara, corrida de dois compradores, logs sem CPF e cinco cenários de migração/rollback em schemas próprios. |
| A06 · P2 · Cancelamento de diálogo durante gravação | Cancelar, Escape e backdrop bloqueados durante upload/PUT. Erro libera fechamento; sucesso fecha e atualiza lista. | Quatro testes administrativos com MatDialog real e Subjects controlando resposta; edição com recarga validada no navegador. |
| A07 · P2 · Senha Unicode excede BCrypt | Validador reutilizável de até 72 bytes UTF-8 no cadastro/login e proteção anterior ao encoder/bootstrap. `400 SENHA_INVALIDA`, sem truncamento; mensagem e validação compartilhada no frontend. | Limites ASCII/acentos/emojis, rejeição de 40 acentos, ausência de persistência e rejeição antes do encoder/autenticador. |
| A08 · P3 · Prazo de reserva ausente/divergente | `reservaAtiva` somente leitura no DTO e data real `expiraEm` no pedido pendente, ativo, vigente e sem cancelamento. Ajuda não fixa duração de 30 minutos. | Oito testes da tela de pedidos cobrem estados e expiração; ajuda, API e documentação alinhadas. |

O conjunto A05/A07 tem 16 execuções Java. A contagem de consultas demonstra eliminação do N+1 nestas páginas; não é teste de capacidade em produção. Na amostra sintética atual de mídia, o JPEG de **1.761.858 bytes** resultou em detalhe de **3.313.862 bytes** e miniatura de **532.613 bytes**. A amostra da auditoria anterior gerava PNG de 36.223.093 bytes; os limites atuais são verificados também por dimensões e tamanho, não por uma comparação de latência entre amostras.

## Reutilização, contratos e substituições

- `LojaTestBase` concentra setup, autenticação e gateways de teste antes duplicáveis; os 19 cenários existentes de `LojaFluxosTest` foram preservados.
- Removidos dos consumidores ativos: leitura integral de mídia com `readAllBytes`, recuperação de checkout dependente da igualdade do carrinho e descarte da tentativa ao editar/sair. Novos caminhos substituem essas implementações no mesmo componente/serviço; não há segunda implementação ativa do fluxo antigo.
- O fallback de registro antigo de checkout é deliberado: só vincula ao comprador após a API provar propriedade do endereço. Registro sem prova fica preservado, com orientação para consultar Meus pedidos na conta de origem. Não há replay cruzado silencioso.
- DTOs, mapper, entidades/repositórios, controllers, tipos Angular, OpenAPI regenerado e coleção Insomnia foram atualizados juntos. A coleção tem 36 requisições, incluindo consulta das versões e miniatura; versões começam vazias, sem assumir `0`.
- Documentos normativos 03–09 e [ADR 0005](../adr/0005-edicao-e-retomada-seguras.md) registram regras atuais. A auditoria anterior permanece como evidência do estado anterior às correções.

## Validação executada

Ambiente: macOS, Java 21.0.9, Spring Boot 4.1.1, PostgreSQL 18.4, Node 24.21.0 e Angular 21.2. Bancos novos exclusivos `loja_fixes_20261020` e `loja_e2e_fixes_20261020`, na porta local 15435. Nenhum banco anterior foi apagado ou corrigido automaticamente.

| Comando/verificação | Resultado |
| --- | --- |
| `./mvnw clean package -Dloja.openapi-export=/private/tmp/loja3d-fixes-20261020/openapi.json` com `TEST_DB_*` exclusivos | **60 testes**, zero falhas/erros/ignorados; JAR gerado |
| Inspeção ZIP do JAR | 112 classes da aplicação; nenhuma fixture E2E, classe de teste ou FakePagamento |
| `npm test -- --watch=false` | **49 testes**, 9 arquivos, todos aprovados |
| `npm run build` | Build de produção aprovado |
| `E2E_CHROME=1 npm run e2e`, com administrador fictício no ambiente | **18 testes**, desktop e celular, todos aprovados (46,2 s) |
| Links locais normativos, JSON Insomnia e OpenAPI | Links resolvidos; schemas de versão, reserva e mídia conferidos contra o gerador |
| `git diff --check` e hashes de `legacy/` | Sem erro de whitespace; legado preservado |

Para reproduzir, configurar runtimes/bancos conforme [Testes](../08_TESTES.md), exportar `TEST_DB_URL/USERNAME/PASSWORD` e credenciais exclusivamente fictícias da fixture. Iniciar `E2eApplication` em 8082 e frontend E2E em 4201 pelo roteiro canônico. A suíte confirma `ambienteTeste=true` antes da jornada e mantém o aviso de simulação.

A primeira rodada Java detectou um problema no próprio teste HTTP: o filtro limpava o contexto antes da chamada direta seguinte; o teste passou a autenticar novamente. A primeira rodada Playwright verificava o corpo de resposta depois do redirecionamento; a prova agora usa os metadados da requisição, a URL e o GET autenticado do mesmo pedido. Esses erros de teste foram corrigidos antes da validação final; não foram ignorados.

## Limites e operação

V5 falha deliberadamente se uma base existente contiver CPF inválido ou colisão após normalização. Os testes comprovam rollback sem apagar/mesclar contas; correção de dados reais exige procedimento administrativo autorizado e backup. Não usar reset/baseline para ultrapassar essa proteção.

Inspeção visual e testes cobrem desktop, celular 390 × 844, tablet, teclado/foco e ausência de overflow. O teste de 200% usa área útil equivalente, não o controle de zoom nativo do navegador. As capturas de checkout/pedido mantêm o aviso de simulação. Contraste não sofreu alteração de tokens nesta entrega; não foi realizada nova auditoria completa por instrumento.

Mercado Pago/Correios reais, Docker/Compose, carga em produção, restauração de backup e Linux/Hermes continuam sem homologação nesta rodada. Nenhuma cobrança real ou publicação foi realizada. A retomada local depende da sessão do navegador; ao encerrar a sessão ou trocar de dispositivo, consultar Meus pedidos.
