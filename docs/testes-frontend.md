# Validação local e roteiro do frontend

> **Registro histórico — execução de 09/10/2026.** Contagens, capturas, processos e caminhos temporários abaixo pertencem àquela sessão. Não comprovam o estado atual. Use [Testes](08_TESTES.md) e [Operação](09_OPERACAO.md) para repetir a validação com a configuração vigente.

## Resultado observado em 09/10/2026

- Backend: Java 21.0.9, Spring Boot 4.1.1, PostgreSQL 18.4 real, Flyway e Hibernate validate. **26 testes**, sem falhas.
- Frontend: Node 24.21.0, Angular 21.2.25 (CLI/build 21.2.26). **4 testes**, sem falhas; build de produção concluído. Lockfile resolvido com **0 vulnerabilidades reportadas** pelo npm.
- Build do JAR concluído. Classes e provedores de fixture E2E não estão no JAR de produção. H2 removido.
- Banco novo `loja_3d_dev`, sem apagar banco anterior; catálogo demonstrativo com três produtos. Nenhuma chamada financeira ou cotação contratual real.
- Navegador Chrome: cadastro, perfil, endereço, catálogo, variantes, carrinho, compra pronta, encomenda e pedido misto concluídos com provedores controlados e aviso visível. Pedido misto validado em viewport **390 × 844**, sem overflow horizontal.
- Comprador foi redirecionado para acesso negado ao abrir administração. Admin editou produto, reabriu o formulário e confirmou persistência. Iniciou/concluiu produção e registrou expedição com rastreamento.
- Reembolso integral passou em testes de serviço/adaptador e no navegador. A confirmação usa o diálogo acessível Angular reaproveitado; a fixture mostrou “Reembolsado”, pedido cancelado e histórico de solicitação/confirmação. Nenhuma movimentação financeira real.
- Aplicação normal sem credenciais informou indisponibilidade de entregas/pagamentos. Não houve aprovação fictícia nessa aplicação.
- Erros 401/403 corrigidos para UTF-8 depois de reprodução HTTP real; regressão automatizada incluída.

Evidências: [desktop](evidencias/loja-3d-desktop.jpg), [celular](evidencias/loja-3d-mobile.jpg), [relatório dos testes](evidencias/validacao.json), [OpenAPI exportado](openapi.json).

Docker/Compose e Linux/servidor Hermes não foram executados nesta validação. PostgreSQL foi iniciado isoladamente no Mac. A homologação dos provedores permanece separada em [homologacao.md](homologacao.md).

## Repetir testes automatizados

Crie um banco **exclusivo**, sem reutilizar dados reais:

```sh
# Se estiver usando o Compose do projeto:
docker compose exec postgres createdb -U loja loja_3d_test
TEST_DB_URL=jdbc:postgresql://localhost:5433/loja_3d_test \
TEST_DB_USERNAME=loja TEST_DB_PASSWORD=loja_local ./mvnw clean package
cd ../loja-virtual-web
npm ci
npm test -- --watch=false
npm run build
```

A suíte mantém suas fixtures identificadas no banco de testes; não trunca tabelas existentes. Para repetir em banco totalmente vazio, crie outro banco e ajuste TEST_DB_URL. Nunca aponte essas variáveis para produção.

Cobertura: anônimo/USER A/USER B/ADMIN; rejeição de clienteId, IDs de criação, preços e elementos nulos; perfil preservando endereços; produto inativo; snapshots; estados terminais; última unidade e capacidade concorrentes; checkout repetido concorrente; cancelamento simultâneo; expiração e liberação única; pagamento tardio com/sem capacidade; assinatura válida/inválida e evento duplicado; eventos fora de ordem; recebedor/valor divergentes; resposta perdida do provedor recuperada pela referência; reembolso integral; timeout/rejeição HTTP; cotação conservadora por volume; upload de imagens e contrato OpenAPI.

## Repetir jornada de navegador com fixtures

Esse ambiente é deliberadamente separado. Usa respostas fictícias apenas para exercitar telas e regras, sem contas externas. A implementação está em `src/test/java/.../E2eApplication.java` e não é empacotada no JAR.

1. Crie um banco vazio chamado `loja_3d_e2e` na instância de testes.
2. Configure `ADMIN_EMAIL=admin@example.test` e uma `ADMIN_PASSWORD` de teste no ambiente (12–72 caracteres; não coloque no Git).
3. Inicie o backend de fixture:

```sh
TEST_DB_URL=jdbc:postgresql://localhost:5433/loja_3d_e2e \
TEST_DB_USERNAME=loja TEST_DB_PASSWORD=loja_local DEMO_SEED=true \
./mvnw spring-boot:test-run \
-Dspring-boot.run.main-class=com.loja.virtual.E2eApplication \
'-Dspring-boot.run.arguments=--server.port=8082 --loja.cors-origins=http://localhost:4201 --loja.conciliacao-ms=1000'
```

4. No frontend: `npm run e2e:serve`. Abra **http://localhost:4201**. Verifique o aviso “AMBIENTE DE TESTES CONTROLADOS”. Sem esse aviso, não considerar o ambiente simulado.
5. Cadastre comprador fictício, complete CPF de teste/telefone e endereço. Faça compras separadas de pronta entrega, encomenda e mista. A fixture retorna diretamente ao pedido; clique em Atualizar para conferir conciliação. Não é uma página real do Mercado Pago.
6. Confira o total retornado pelo backend, preparação de 5 dias úteis para a opção azul demonstrativa, carrinho esvaziado e estados independentes.
7. Com comprador, abrir `/admin` deve negar acesso. Com administrador, editar catálogo, saldo e limites; acessar fila de produção; iniciar/concluir produção; informar rastreamento; confirmar entrega. Pedido enviado/entregue não admite reembolso neste MVP.
8. Para testar reembolso, use outro pedido pago ainda não enviado. A fixture não movimenta dinheiro. Confirme também que o estoque/capacidade não são liberados duas vezes.
9. Repetir em desktop e 390 × 844; usar teclado nos formulários e navegação. Verificar vazio, erro, carregamento e falta de configuração.

## Ambiente que estava disponível em 09/10/2026 (histórico)

- Loja normal: http://localhost:4200
- API normal: http://localhost:8080/api
- PostgreSQL isolado: porta 15432; banco `loja_3d_dev`, usuário `loja`, autenticação local de teste. Dados em `/private/tmp/loja-3d-pg` (temporários, não usar como persistência de produção).
- Essa instância normal possui catálogo demonstrativo e cadastro público; administrador precisa ser configurado por bootstrap conforme README. Integrações externas estão indisponíveis até configurar credenciais.

Não se afirma que esses processos continuam ativos. O script atual usa a instância compartilhada na porta 5432, conforme [Operação](09_OPERACAO.md); `/private/tmp/loja-3d-pg` acima identifica somente a execução histórica. Os processos locais podem terminar ao encerrar a sessão/máquina. Para uma execução durável e reproduzível, use o Compose/instância própria e os comandos do README. O banco antigo não foi apagado. Nenhum commit, push ou deploy foi realizado.
