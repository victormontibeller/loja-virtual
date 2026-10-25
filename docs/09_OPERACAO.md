# Operação

## Ambientes locais

| Ambiente | PostgreSQL | API / frontend | Persistência |
| --- | --- | --- | --- |
| Compose de desenvolvimento | `127.0.0.1:5432`, `loja_3d_dev` | 8080 / 4200 | Volume `loja_3d_pg` |
| Script macOS local | `127.0.0.1:5432`, `loja_3d_dev` | 8080 / 4200 | Instância compartilhada com Schools, fora do projeto |
| Testes de backend | Banco exclusivo em `TEST_DB_URL` | Conforme suíte | Sem limpeza destrutiva automática |
| Fixture de navegador | Banco exclusivo `loja_3d_e2e` | 8082 / 4201 | Somente dados fictícios |

Não iniciar duas instâncias sobre as mesmas portas. O caminho `/private/tmp/loja-3d-pg` pertence à validação histórica de 09/10 e não é o banco configurado pelo script atual.

### Compose ou PostgreSQL externo

Copie `.env.example` para `.env` e preencha `DB_USERNAME` e `DB_PASSWORD` com as credenciais locais. O Compose lê `.env` automaticamente; o Maven exige que as variáveis sejam exportadas:

```sh
set -a
. ./.env
set +a
docker compose up -d postgres
DEMO_SEED=true ./mvnw spring-boot:run
```

Em outro terminal:

```sh
cd ../loja-virtual-web
nvm use
npm ci
npm start
```

Para instância externa, definir `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Para instalação inicial, usar banco vazio dedicado; não aplicar baseline ou converter automaticamente o antigo CRUD. O Compose fixa PostgreSQL 18.3 e expõe a porta somente no loopback. É uma alternativa à instância local, não deve rodar simultaneamente na mesma porta. Usuário e senha não têm valores padrão versionados; o Compose recusa iniciar sem as variáveis obrigatórias. Em volumes Compose já inicializados, mudar essas variáveis não altera usuários ou senhas existentes; preservar o volume e migrar explicitamente antes de reutilizá-lo.

### macOS sem Docker

```sh
# Terminal 1, raiz do backend:
bash scripts/dev-local.sh backend
# Terminal 2, raiz do backend:
bash scripts/dev-local.sh frontend
```

O script usa PostgreSQL em `/usr/local/opt/postgresql@18/bin`, Java em `$HOME/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home` e Node em `var/tools/node-v24.21.0-darwin-x64/bin`. Esses caminhos são específicos desta máquina. Ajustar `LOJA_PG_BIN`, `LOJA_JAVA_HOME` e `LOJA_NODE_BIN` para instalações equivalentes; não alterar runtimes globais.

O script conecta à instância PostgreSQL 18 do Schools em `127.0.0.1:5432`, com credenciais do `.env` local (ignorado pelo Git) ou do ambiente, mantendo o banco `loja_3d_dev` separado de `schools_db`. Inicie o serviço com `brew services start postgresql@18` quando necessário. O script não inicializa nem encerra clusters compartilhados. As variáveis já definidas no ambiente têm prioridade sobre o `.env`; usuário e senha são obrigatórios. `DB_HOST`, `DB_PORT`, `DB_USERNAME` e `DB_PASSWORD` permitem sobrescrever a conexão; `DB_URL` explícita no backend usa diretamente o banco informado.

O cluster anterior em `var/postgres-local` e seu arquivo de senha são preservados e ignorados pelo Git. Se o banco de destino ainda não existir e houver esse cluster antigo, o script exige transferência por dump/restore antes de continuar. Nunca copiar arquivos físicos com o PostgreSQL em execução; usar backup lógico.

Ctrl+C encerra backend/frontend. `bash scripts/dev-local.sh parar-banco` recusa encerrar o PostgreSQL compartilhado para não afetar Schools. `bash scripts/dev-local.sh banco` verifica a conexão e cria somente `loja_3d_dev` se necessário, respeitando a proteção do cluster antigo. O script de backend habilita `DEMO_SEED=true` por padrão; sobrescrever explicitamente se não desejar catálogo demonstrativo.

## Configuração

| Variável | Comportamento |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` por padrão; `prod` exige banco e JWT no ambiente |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Banco dedicado de dev/prod |
| `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD` | Banco exclusivo dos testes |
| `JWT_SECRET` | Prod: ao menos 64 caracteres hexadecimais; chave dev/test não é secreta |
| `JWT_EXPIRATION` | Duração em milissegundos; padrão 3600000 |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Bootstrap optativo; senha de 12–72 caracteres e no máximo 72 bytes UTF-8 |
| `DEMO_SEED` | Catálogo demonstrativo idempotente; propriedade padrão false |
| `FRONTEND_URL`, `CORS_ORIGINS` | URL pública e lista de origens autorizadas |
| `MEDIA_DIR` | Diretório persistente de imagens; padrão `./var/media` |
| `MP_ACCESS_TOKEN`, `MP_WEBHOOK_SECRET`, `MP_RECEBEDOR_ID` | Credenciais, assinatura e recebedor Mercado Pago |
| `MP_LIVE_MODE` | Padrão false; habilitar produção somente após homologação |
| `CEP_ORIGEM`, `CORREIOS_SERVICOS` | CEP de oito dígitos e códigos separados por vírgula |
| `CORREIOS_TOKEN` | Token/subdelegação; renovação operacional |
| `CORREIOS_PRECO_URL`, `CORREIOS_PRAZO_URL` | Bases do contrato; defaults usam `apihom.correios.com.br` |
| `RESERVA_MINUTOS` | Padrão 30; entre 1 e 60 |
| `FERIADOS` | Datas ISO separadas por vírgula; preparação usa dias úteis |
| `PORT` | Porta do backend; padrão 8080 |

Não duplicar segredos em arquivos versionados ou no Angular. A configuração sem credenciais deve resultar em 503 nas operações correspondentes. `/api/integracoes/status` informa disponibilidade de configuração; não comprova homologação ou saúde em tempo real da conta externa.

## Tarefas e diagnóstico

O volume `MEDIA_DIR` contém os originais e os subdiretórios `detalhes/` e `miniaturas/`. Novos uploads são reencodados com até 1200 px/5 MiB e miniaturas até 480 px/1 MiB; PNGs antigos têm derivados gerados sob demanda, sem sobrescrever o original. A instância limita a dois processamentos de imagem simultâneos, com espera de até 10 segundos; saturação retorna 503 `MIDIA_OCUPADA`. Leituras em cache usam streaming, ETag e Last-Modified. Preservar todo o volume no backup e permitir escrita nos subdiretórios.

Checkout guarda comando e chave em `sessionStorage` por comprador. Após resposta incerta, usar “Recuperar tentativa de pagamento” antes de iniciar outra compra. O registro antigo sem comprador só migra quando a API comprova propriedade do endereço; se essa prova não estiver disponível, o registro permanece e a interface orienta consultar Meus pedidos na conta de origem. Não apagar o armazenamento para contornar uma compra de resultado incerto.

`ConciliacaoJob` executa, por padrão, a cada 30 segundos (`loja.conciliacao-ms`). Expira reservas, processa eventos persistidos e retoma tentativas de criação/pagamento/reembolso. Eventos têm tentativas, próxima execução e código seguro de falha; falhas de tentativas são rotacionadas para não bloquear as posteriores.

| Sintoma | Verificação segura |
| --- | --- |
| Frete/pagamento indisponível | Configuração, conectividade e validade de credenciais; consultar o roteiro de homologação |
| Pedido permanece pendente | Tentativa/evento persistido, execução do job, referência e consulta ao provedor |
| Pagamento em revisão | Capacidade/estoque e cancelamento prévio; resolver por reembolso administrativo quando aplicável |
| Cotação rejeitada | Expiração, endereço/carrinho alterado, preço/prazo externo alterado; recalcular |
| Aplicação não inicia com schema incompatível | Histórico Flyway, migrations e banco escolhido; nunca habilitar reset/baseline para contornar |
| Migração bloqueada por `CPF_MIGRACAO_INVALIDO`/`CPF_MIGRACAO_COLISAO` | Preservar banco, fazer backup e resolver os documentos por procedimento administrativo autorizado; reaplicar V5 sem reset/baseline. Ver [banco e concorrência](05_BANCO_E_CONCORRENCIA.md). |
| Imagens ausentes | Volume e permissões de `MEDIA_DIR`, configuração da URL e backup |

Actuator expõe `health` sem detalhes; não existe painel operacional dedicado de filas nesta versão. Inspeção administrativa do banco deve ser somente leitura, sem exportar dados pessoais ou segredos. Não corrigir pagamento alterando status diretamente no SQL.

## Preparação para Linux/Hermes

Publicação não foi realizada por esta documentação. Antes de autorizar o go-live:

1. Homologar Mercado Pago/Correios e registrar [os cenários exigidos](homologacao.md).
2. Provisionar Java 21, PostgreSQL 18 e volume persistente de mídia; configurar segredos fora do repositório.
3. Executar build/testes e validar o artefato em Linux. Servir Angular com fallback para `index.html`, encaminhar `/api` à API e disponibilizar HTTPS.
4. Configurar origens, URL do frontend, webhook HTTPS `/api/webhooks/mercadopago`, recebedor e ambiente financeiro corretos.
5. Aplicar Flyway de forma coordenada antes de ampliar réplicas. Validar comportamento dos jobs/locks com a topologia efetiva.
6. Fazer backup de banco e mídia e ensaiar restauração em ambiente isolado. Documentar responsável, retenção, monitoramento e procedimento de retorno antes da publicação.
7. Conferir feriados, medidas já embaladas, serviços de frete, processamento de pedidos e reembolsos em revisão.

Testes em macOS não validam a imagem ou o host Linux. Não declarar Docker, réplicas, restore, domínio, HTTPS ou Hermes aprovados sem execução documentada. Uma futura publicação exige autorização específica; nenhum comando desta página publica automaticamente.
