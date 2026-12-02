# Loja 3D

Loja de peças de impressão 3D a pronta entrega e sob encomenda. Backend Java 21/Spring Boot 4.1.1, PostgreSQL 18 e frontend Angular 21.2/Node 24 no mesmo repositório. A aplicação normal não simula frete, pagamentos nem envio de emails.

## Organização do repositório

- `backend/`: API, migrations, testes Java, Maven Wrapper, Compose, configuração local e coleção Insomnia.
- `frontend/`: aplicação Angular, testes de interface e arquivos legados preservados.
- `docs/`: documentação compartilhada, contratos, decisões e evidências históricas.

O histórico Git permanece no repositório original, sem reescrita. A reorganização e o mapeamento dos caminhos anteriores estão no [ADR 0006](docs/adr/0006-monorepo.md). Cada aplicação mantém suas dependências e seu próprio build.

## Iniciar localmente

Neste Mac, abra `ACESSOS.html` na raiz para consultar os links da vitrine e do painel e copiar o e-mail e a senha das contas locais de comprador e administrador. `ACESSOS.txt` traz as mesmas informações em texto. Ambos são atalhos para arquivos privados fora do OneDrive e ficam fora do Git.

Com Java 21 e Node 24 disponíveis, use o PostgreSQL 18 local já existente ou, alternativamente, o Compose (não execute ambos na porta 5432):

Copie `backend/.env.example` para `backend/.env` e preencha as credenciais locais. O `.env` é ignorado pelo Git. A partir da raiz do repositório, entre no backend e carregue as variáveis antes de iniciar diretamente pelo Maven:

```sh
cd backend
set -a
. ./.env
set +a
docker compose up -d postgres
DEMO_SEED=true ./mvnw spring-boot:run
```

Em outro terminal, a partir da raiz do repositório:

```sh
cd frontend
nvm use
npm ci
npm start
```

Loja: [localhost:4200](http://localhost:4200) · API: `http://localhost:8080/api` · [Swagger](http://localhost:8080/api/swagger-ui.html).

O Compose usa banco `loja_3d_dev`, porta 5432 e credenciais obrigatórias em `DB_USERNAME`/`DB_PASSWORD`. Para PostgreSQL externo, configurar `DB_URL/DB_USERNAME/DB_PASSWORD`. A instalação inicial exige banco vazio dedicado; Flyway nunca apaga ou converte automaticamente o banco antigo.

Neste Mac, a alternativa sem Docker, a partir da raiz do repositório, é `bash backend/scripts/dev-local.sh backend` e, em outro terminal, `bash backend/scripts/dev-local.sh frontend`. Ela usa a mesma instância do Schools em `127.0.0.1:5432`, com credenciais carregadas de `backend/.env` ou do ambiente e banco separado `loja_3d_dev`; caminhos de runtime e operação estão no [guia de operação](docs/09_OPERACAO.md).

## Recuperação de senha

Clientes e administradores têm recuperação por email com link de uso único válido por 30 minutos. A redefinição encerra as sessões anteriores, preservando carrinho e tentativas de checkout. O envio usa Resend e exige `RESEND_API_KEY`, `RESEND_FROM`, `RECUPERACAO_EMAIL_CHAVE` e `FRONTEND_URL`; sem configuração, retorna `503` explícito. Consulte a [operação](docs/09_OPERACAO.md#recuperação-de-senha-e-resend) e a [homologação Resend pendente](docs/homologacao.md#resend--recuperação-de-senha) antes de habilitar o envio real.

## Documentação e validação

- [Índice normativo](docs/README.md): produto, arquitetura, engenharia, segurança, banco, API e interface.
- [Design system](docs/07_DESIGN_SYSTEM.md): identidade azul, menu lateral, componentes e acessibilidade.
- [Testes](docs/08_TESTES.md): PostgreSQL exclusivo, Angular, Playwright e fixture de navegador.
- [Operação e configuração](docs/09_OPERACAO.md): variáveis, ambientes, diagnóstico e preparação para Linux/Hermes.
- [Critérios de conclusão](docs/10_DEFINITION_OF_DONE.md) e [ADRs](docs/adr/README.md).
- [Insomnia](backend/insomnia/README.md), [histórico de validações](docs/historico/README.md) e [homologação externa pendente](docs/homologacao.md).

Em `backend/`, `./mvnw test` e `./mvnw clean package` exigem banco exclusivo configurado com `TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD`. O JAR fica em `backend/target/`. Em `frontend/`, usar `npm test -- --watch=false`, `npm run build` e `npm run e2e` conforme o guia de testes.

`DEMO_SEED=true` cria catálogo demonstrativo optativo e idempotente. Administrador é criado por `ADMIN_EMAIL`/`ADMIN_PASSWORD`; não há cadastro público de ADMIN. Não colocar segredos no Git ou no Angular. Publicação e homologação Mercado Pago/Correios/Resend não são comprovadas pelos testes locais.
