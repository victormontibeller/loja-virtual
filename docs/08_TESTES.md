# Testes e evidências

## Preparação

Usar Java 21, Node 24 e PostgreSQL 18. Bancos de teste são exclusivos, sem dados reais; definir `TEST_DB_URL`, `TEST_DB_USERNAME` e `TEST_DB_PASSWORD`. Não usar H2, reset automático ou banco de produção.

Exemplo com o Compose local, começando na raiz do repositório:

```sh
cd backend
set -a
. ./.env
set +a
docker compose up -d postgres
# Criar uma vez; se já existir, não remover nem recriar automaticamente.
docker compose exec postgres createdb -U "$DB_USERNAME" loja_3d_test
export TEST_DB_URL=jdbc:postgresql://127.0.0.1:5432/loja_3d_test
export TEST_DB_USERNAME="$DB_USERNAME"
export TEST_DB_PASSWORD="$DB_PASSWORD"
./mvnw test
./mvnw clean package
```

Preencha `backend/.env` a partir de `backend/.env.example` antes desses comandos. O perfil test usa porta 5432 e banco `loja_3d_test`; usuário e senha devem ser informados por `TEST_DB_USERNAME` e `TEST_DB_PASSWORD`.

A instância local compartilhada com Schools usa a mesma conexão do Compose acima; não iniciar os dois servidores na mesma porta. Criar um banco de teste separado e exportar as mesmas variáveis. O script cria somente `loja_3d_dev`; não cria banco de testes.

No frontend, em outro terminal a partir da raiz do repositório:

```sh
cd frontend
nvm use
npm ci
npm test -- --watch=false
npm run build
```

O JAR fica em `backend/target/` e o build Angular em `frontend/dist/loja-virtual-web/browser`. Verificar o conteúdo do JAR para confirmar ausência de `E2eApplication` e seus provedores; testes precisam permanecer em `backend/src/test`.

## Camadas de verificação

| Camada | O que comprova | Limite |
| --- | --- | --- |
| `LojaFluxosTest` em PostgreSQL | Regras de compra, propriedade, estado e concorrência | Não comprova contas externas |
| `CatalogoConcorrenciaTest`, `CheckoutRetomadaTest` | Edição obsoleta/concorrente e repetição do checkout com cotação expirada | Executar em PostgreSQL exclusivo |
| `ListagensQueryTest` | Orçamento SQL constante entre páginas de 1 e 20 itens: catálogo até 4, pedidos até 5 | Não é ensaio de carga ou latência |
| `IdentidadeRegressaoTest`, `CpfMigrationTest`, `SenhaBcryptTest` | CPF canônico/concorrente, rollback de migração, limites UTF-8 e logs sem CPF | Migrações removem somente schemas criados pelos próprios testes |
| `MediaServiceTest` | Limites de saída, alpha/proporção, derivados antigos, concorrência, streaming e cache | Não mede CDN ou tráfego de produção |
| `GatewaysTest` | Contratos dos adaptadores com HTTP controlado | Não comprova serviço contratado |
| Recuperação de senha em PostgreSQL | Uso único, versões de sessão, limites, concorrência e fila persistida | Não comprova entrega real de email |
| `ResendEmailGatewayTest`, `EmailCriptografiaTest` | HTTP controlado, classificação de falhas, `Retry-After`, payload protegido e idempotência | Não comprova domínio, DNS ou caixa postal |
| `OpenApiContratoTest` | Parâmetros de paginação e schema de erros do contrato gerado | Não substitui regressões de negócio ou homologação |
| `ValidacaoContratoTest` | Mensagens PT-BR, ordem estável, coleções aninhadas, prioridade BCrypt e ausência de valores rejeitados nas respostas | Executar com PostgreSQL exclusivo; não substitui testes de negócio |
| `ExcecoesContratoTest`, `ExcecoesInternasTest` | 404 para ausências e propriedade, 400 de negócio com estado preservado, duplicidade, corrida de autenticação e distinção de falha interna | Contrato usa PostgreSQL; testes internos isolam falhas com repositórios controlados |
| Testes Angular | Estado da UI, serviços, sessão e filtros | Não comprovam layout real |
| Playwright com respostas controladas | Navegação, interações, estados e apresentação | Não comprova transações reais |
| Navegador com `E2eApplication` | Frontend + API + PostgreSQL com provedores fictícios | Não é homologação Mercado Pago/Correios |
| Homologação externa | Compatibilidade com as contas e serviços configurados | Exige roteiro e registro próprios |

Não afirmar aprovação atual com base em contagens de execução anterior. Evidências atuais devem conter data, base/diff, versões, banco/portas sem segredos, comando, resultado e limitações.

## Regressões obrigatórias

- Segurança: anônimo, USER A, USER B e ADMIN; propriedade de perfil/endereço/pedido; rota administrativa e service; token limitado à API.
- Entrada: rejeição de `clienteId`, role, IDs de criação, preços, totais, campos desconhecidos e elementos nulos.
- Integridade: atualização de perfil preserva endereços; snapshot não muda após edição de catálogo/perfil; produto inativo não fica público.
- Concorrência PostgreSQL: última unidade, limite de encomendas, checkout repetido, cancelamento concorrente e liberação única.
- Financeiro: assinatura, referência, valor, recebedor e ambiente; duplicatas e ordem dos eventos; pagamento tardio com/sem capacidade; estado terminal; timeout e recuperação; reembolso confirmado.
- Frete: cada unidade como volume embalado, preço/prazo alterado, endereço/carrinho alterado e cotação expirada.
- Catálogo: formulário anterior a uma venda não restaura estoque; dois editores não sobrescrevem versões; versão retornada após flush é utilizável na próxima edição.
- Retomada: perda da resposta depois de criação real, recarga, retorno à rota, carrinho alterado e troca de conta preservam comando/chave e isolamento. Armazenamento indisponível deve impedir envio sem recuperação.
- Interface: Cancelar/Escape/backdrop bloqueados durante gravação; erro libera o diálogo e sucesso atualiza a lista. Reserva exibe a data da API apenas quando pendente, ativa e vigente.

## Ficha da peça, estimativa de entrega e carrinho

- Cadastrar e reordenar fotos próprias em dois SKUs e verificar galeria geral, medidas parciais ou ausentes, edição por cliente legado e contagem de consultas do catálogo. As dimensões embaladas usadas no frete devem permanecer independentes.
- Compartilhar a variação, inspecionar o HTML e reabrir o link no navegador. Conferir nome, imagem absoluta, SKU selecionado e estados de opção esgotada, removida e produto inativo. Para homologar a aparência da prévia no WhatsApp, testar o link público HTTPS acessível ao serviço.
- Consultar frete por CEP antes do login, trocar a quantidade durante a consulta e conferir que a resposta anterior deixa de valer. Exercitar CEP inválido, SKU indisponível, limite por IP/instância e indisponibilidade do provedor. Asserir que a estimativa não gravou cotação nem alterou reservas.
- Completar os dados e cadastrar ou editar endereço no carrinho. Conferir o endereço selecionado após salvar, o recálculo do frete e a preservação da tentativa quando há compra de resultado incerto. Usar usuários distintos para comprovar propriedade dos dados.

## Recuperação de senha

Executar a suíte de backend com PostgreSQL exclusivo e remetente/provedor controlados de teste, sem credenciais reais. Validar:

- USER e ADMIN sem cliente associado; email normalizado; conta inexistente e limite por email com a mesma resposta neutra; configuração ausente com `503` uniforme.
- Token válido, inválido, expirado e reutilizado; consumo concorrente do mesmo token e de tokens distintos da mesma conta, com um único sucesso; solicitação repetida preservando links ainda válidos.
- Senha antiga rejeitada e nova aceita; mínimo de 10 caracteres para USER, 12 para ADMIN, limite de 72 bytes UTF-8; nenhuma alteração em papéis, clientes ou dados comerciais.
- JWT anterior rejeitado e novo aceito; JWT legado sem versão válido somente na versão zero; login concorrente com redefinição sem obter a nova versão a partir da senha antiga.
- Limites de email e IP, inclusive concorrentes; cabeçalho `X-Forwarded-For` arbitrário não contorna o limite. `429` usa o envelope comum.
- Fila retomada após lease/reinício, HTTP fora de transação, payload e `Idempotency-Key` estáveis nos retries; timeout, `429`, `Retry-After`, erro permanente, limite de tentativas e expiração.
- Hash sem token em claro na recuperação; payload cifrado na fila; remoção do conteúdo após conclusão/expiração; erros e logs sem senha, token, destinatário ou resposta bruta externa.

No frontend, testar solicitação e redefinição, confirmação da senha, estados de envio/erro/sucesso e navegação acessível. Verificar que o fragmento é retirado da URL, o token não vai para storage e o atalho de conteúdo não perde o token já capturado. Recarregamento deve orientar a reabrir o link. Após redefinição ou `401`, preservar carrinho e tentativas de checkout; uma resposta antiga não pode apagar sessão mais recente.

Playwright pode controlar as respostas dos endpoints de recuperação para conferir a interface. A cobertura transacional permanece nos testes PostgreSQL. Não expor endpoint que revele tokens na aplicação normal. Provedores fictícios ficam exclusivamente em `backend/src/test`; o roteiro de [homologação Resend](homologacao.md#resend--recuperação-de-senha) registra separadamente a entrega real.

## Playwright e inspeção visual

Executar `npm run e2e` em `frontend/` para a suíte em `frontend/e2e/*.spec.ts`, configurada por `frontend/playwright.config.ts`. Antes, iniciar `E2eApplication` na porta 8082 com banco exclusivo, conforme a próxima seção. A configuração Playwright inicializa o frontend em 4201; não iniciar um segundo servidor na mesma porta.

Instalar Chromium quando a máquina ainda não o tiver (`npx playwright install chromium`). Como alternativa, `E2E_CHROME=1 npm run e2e` usa o Chrome já instalado. A suíte usa desktop 1440 × 1000 e celular 390 × 844. Também verifica reflow em 768 × 1024, 1280 × 600 e 640 × 450 (área útil equivalente a 200% em 1280 × 900). Essa emulação não deve ser descrita como aferição do controle de zoom nativo. Os testes da jornada criam compradores e produtos próprios identificados por `e2e-compra-`, preservam o histórico e desativam esses produtos ao concluir. Não truncam o banco nem consomem o estoque demonstrativo. Requisições eventualmente interceptadas são fixtures explícitas; não usar credenciais externas.

Cobrir catálogo vazio e erro, família, busca, modalidade, disponibilidade, ordenação e página na URL, retorno/avanço/recarregamento, respostas fora de ordem, imagem ausente, variantes sem disponibilidade, carrinho, cotação/checkout controlados, perfil/pedidos, acesso administrativo negado/permitido e página inexistente.

No painel móvel, verificar abertura por teclado, foco contido, Escape, botão de fechar, seleção e retorno de foco. Inspecionar 390 × 844, tablet, desktop, zoom de 200%, contraste e ausência de overflow. Confirmar que botões ou diálogos não ficam cobertos por resumos fixos.

Para verificar o tema, começar com o navegador em modo escuro e armazenamento vazio. A loja deve abrir em tema claro. Alternar por teclado ao lado de Minha conta, abrir a galeria de uma peça e navegar até o carrinho. Conferir a escolha após recarregar e ao alternar em outra aba. Repetir na gestão com o editor de produto e o diálogo de confirmação abertos. Conferir o nome acessível do botão, o anel de foco e o contraste de campos, avisos e ações nos dois temas. Com `localStorage` bloqueado, a alternância deve funcionar durante a navegação na mesma aba.

## Integração de navegador com API real e provedores fictícios

1. Criar banco exclusivo `loja_3d_e2e` e exportar `TEST_DB_URL/USERNAME/PASSWORD` correspondentes.
2. Configurar `ADMIN_EMAIL=admin@example.test` e uma senha fictícia de 12–72 caracteres e no máximo 72 bytes UTF-8 em `ADMIN_PASSWORD`, fora do Git.
3. Em `backend/`, iniciar:

```sh
FRONTEND_URL=http://localhost:4201 API_PUBLICA_URL=http://localhost:8082/api \
DEMO_SEED=true ./mvnw spring-boot:test-run \
  -Dspring-boot.run.main-class=com.loja.virtual.E2eApplication \
  '-Dspring-boot.run.arguments=--server.port=8082 --loja.cors-origins=http://localhost:4201,http://127.0.0.1:4201 --loja.conciliacao-ms=1000'
```

4. No terminal em `frontend/`, definir `E2E_ADMIN_EMAIL` e `E2E_ADMIN_PASSWORD` com o mesmo administrador fictício configurado na API e executar `npm run e2e`. Para inspeção manual, executar `npm run e2e:serve` e abrir `http://localhost:4201`. Confirmar o aviso “AMBIENTE DE TESTES CONTROLADOS”. Não executar dois servidores em 4201 simultaneamente.
5. Cadastrar comprador fictício, completar CPF/telefone e endereço. Comprar pronta entrega, encomenda e pedido misto; atualizar o pedido após conciliação.
6. Com administrador, editar catálogo, iniciar/concluir produção, expedir e confirmar entrega. Usar outro pedido pago ainda não enviado para reembolso.
7. Conferir que a aplicação normal sem credenciais exibe indisponibilidade, sem ofertas ou aprovação fictícias.

O cronograma normal de conciliação é 30 segundos; a fixture usa intervalo de 1 segundo no comando acima. Não confundir o redirecionamento da fixture com checkout real do Mercado Pago.

## Regressões de vitrine e gestão

- Em 390 × 844, verificar foto ou placeholder, nome, preço e modalidade do primeiro cartão. Comparar uma variação vendável e outra esgotada e testar a capa quando só a variação tem imagem.
- Abrir e fechar a galeria pelo teclado, conferir a opção do link no carrinho e colar dados com máscara antes da cotação. Reabrir um carrinho antigo acima do limite e ajustar os itens antes da compra.
- Comparar os totais de pendências com as filas paginadas. Abrir um pedido e retornar à origem. Provocar um conflito real de versão e conferir a mensagem na mesma área do botão de salvar.

## Registro de resultados

Os resultados de 09/10 estão no [relato histórico](testes-frontend.md). Novas entregas registram evidência datada em `docs/historico/`, sem sobrescrever resultados antigos ou afirmar que processos daquela sessão continuam ativos. Homologação externa, Docker/Compose e execução Linux/Hermes precisam de evidência própria.
