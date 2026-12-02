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

Copie `backend/.env.example` para `backend/.env` e preencha `DB_USERNAME` e `DB_PASSWORD` com as credenciais locais. O Compose lê o `.env` desse diretório automaticamente; o Maven exige que as variáveis sejam exportadas. A partir da raiz do repositório:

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

Para instância externa, definir `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Para instalação inicial, usar banco vazio dedicado; não aplicar baseline ou converter automaticamente o antigo CRUD. O Compose fixa PostgreSQL 18.3 e expõe a porta somente no loopback. É uma alternativa à instância local, não deve rodar simultaneamente na mesma porta. Usuário e senha não têm valores padrão versionados; o Compose recusa iniciar sem as variáveis obrigatórias. Em volumes Compose já inicializados, mudar essas variáveis não altera usuários ou senhas existentes; preservar o volume e migrar explicitamente antes de reutilizá-lo.

O arquivo `backend/compose.yaml` mantém o nome de projeto `loja-virtual` explicitamente, preservando a identidade usada antes da reorganização. Não apagar nem recriar volumes para ajustar caminhos. Configuração local, imagens e runtimes foram mantidos em `backend/.env` e `backend/var/`; o histórico da mudança está no [ADR 0006](adr/0006-monorepo.md).

### macOS sem Docker

```sh
# Terminal 1, raiz do repositório:
bash backend/scripts/dev-local.sh backend
# Terminal 2, raiz do repositório:
bash backend/scripts/dev-local.sh frontend
```

O script usa PostgreSQL em `/usr/local/opt/postgresql@18/bin`, Java em `$HOME/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home` e Node em `backend/var/tools/node-v24.21.0-darwin-x64/bin`. Esses caminhos são específicos desta máquina. Ajustar `LOJA_PG_BIN`, `LOJA_JAVA_HOME` e `LOJA_NODE_BIN` para instalações equivalentes; não alterar runtimes globais.

O script conecta à instância PostgreSQL 18 do Schools em `127.0.0.1:5432`, com credenciais de `backend/.env` (ignorado pelo Git) ou do ambiente, mantendo o banco `loja_3d_dev` separado de `schools_db`. Inicie o serviço com `brew services start postgresql@18` quando necessário. O script não inicializa nem encerra clusters compartilhados. As variáveis já definidas no ambiente têm prioridade sobre o `.env`; usuário e senha são obrigatórios. `DB_HOST`, `DB_PORT`, `DB_USERNAME` e `DB_PASSWORD` permitem sobrescrever a conexão; `DB_URL` explícita no backend usa diretamente o banco informado.

O cluster anterior em `backend/var/postgres-local` e seu arquivo de senha são preservados e ignorados pelo Git. Se o banco de destino ainda não existir e houver esse cluster antigo, o script exige transferência por dump/restore antes de continuar. Nunca copiar arquivos físicos com o PostgreSQL em execução; usar backup lógico.

Ctrl+C encerra backend/frontend. Na raiz do repositório, `bash backend/scripts/dev-local.sh parar-banco` recusa encerrar o PostgreSQL compartilhado para não afetar Schools. `bash backend/scripts/dev-local.sh banco` verifica a conexão e cria somente `loja_3d_dev` se necessário, respeitando a proteção do cluster antigo. O script de backend habilita `DEMO_SEED=true` por padrão; sobrescrever explicitamente se não desejar catálogo demonstrativo.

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
| `FRONTEND_URL`, `CORS_ORIGINS` | URL pública e lista de origens autorizadas; link de recuperação exige HTTPS em produção |
| `API_PUBLICA_URL` | Base absoluta da API usada nas prévias de compartilhamento, incluindo `/api`. Com frontend e API em origens diferentes, definir a URL externa da API explicitamente. |
| `RESEND_API_KEY` | Chave do Resend para envio; somente no ambiente do backend |
| `RESEND_FROM` | Remetente autorizado no domínio verificado do Resend, por exemplo `Loja 3D <acesso@seu-dominio>` |
| `RECUPERACAO_EMAIL_CHAVE` | Chave AES de 32 bytes, representada por exatamente 64 caracteres hexadecimais, para payloads temporários da fila |
| `MEDIA_DIR` | Diretório persistente de imagens; padrão `./var/media`, resolvido em `backend/var/media` ao iniciar em `backend/` |
| `MP_ACCESS_TOKEN`, `MP_WEBHOOK_SECRET`, `MP_RECEBEDOR_ID` | Credenciais, assinatura e recebedor Mercado Pago |
| `MP_LIVE_MODE` | Padrão false; habilitar produção somente após homologação |
| `CEP_ORIGEM`, `CORREIOS_SERVICOS` | CEP de oito dígitos e códigos separados por vírgula |
| `CORREIOS_TOKEN` | Token/subdelegação; renovação operacional |
| `CORREIOS_PRECO_URL`, `CORREIOS_PRAZO_URL` | Bases do contrato; defaults usam `apihom.correios.com.br` |
| `RESERVA_MINUTOS` | Padrão 30; entre 1 e 60 |
| `FERIADOS` | Datas ISO separadas por vírgula; preparação usa dias úteis |
| `PORT` | Porta do backend; padrão 8080 |

Não duplicar segredos em arquivos versionados ou no Angular. A configuração sem credenciais deve resultar em 503 nas operações correspondentes. `/api/integracoes/status` informa disponibilidade de configuração; não comprova homologação ou saúde em tempo real da conta externa.

## Ficha da peça e compartilhamento

Flyway V7 acrescenta ao SKU a galeria e as medidas opcionais da peça. Para registros existentes, a galeria começa vazia e as medidas ficam sem valor. Cadastre fotos reais e medidas sem embalagem pelo painel administrativo. O catálogo usa as fotos gerais enquanto a variação aguarda fotos próprias.

O HTML público do compartilhamento aponta para a loja em `FRONTEND_URL`. Links da prévia e imagens usam `API_PUBLICA_URL`, cujo padrão é a origem configurada em `FRONTEND_URL` seguida de `/api`. Para `localhost` e `127.0.0.1`, o padrão usa a porta do backend. Em produção, configurar ambas com as URLs HTTPS acessíveis externamente e verificar se o serviço de mensagens consegue ler o HTML e a imagem sem login. No E2E com portas separadas, usar `FRONTEND_URL=http://localhost:4201` e `API_PUBLICA_URL=http://localhost:8082/api`.

A estimativa pública e a cotação do checkout dependem da mesma integração Correios. A primeira limita consultas por IP remoto e por instância, em memória, por minuto. Em uma implantação com proxy ou várias réplicas, observar a origem das conexões e a soma dos limites das instâncias.

## Recuperação de senha e Resend

O envio exige `RESEND_API_KEY`, `RESEND_FROM`, `RECUPERACAO_EMAIL_CHAVE` e `FRONTEND_URL` válidos no backend. `FRONTEND_URL` é a única origem dos links; em produção deve usar HTTPS. Sem configuração, `POST /api/auth/recuperacao-senha` retorna `503 RECUPERACAO_INDISPONIVEL` para qualquer email, sem envio simulado. A redefinição de um token já emitido não depende de uma nova chamada ao provedor.

A migração V6 adiciona estado de recuperação, versão de sessão, fila e controle de limites sem alterar senhas, papéis ou clientes existentes. Aplique com Flyway e Hibernate `validate`, preservando o histórico. JWTs legados continuam válidos somente enquanto a conta está na versão zero; depois de uma redefinição, as sessões anteriores precisam de novo login.

O worker usa registros persistidos e lease para retomar envios após reinício. O HTTP ao Resend ocorre fora da transação. O `EmailJob` tem agendador próprio (`emailTaskScheduler`), separado do agendador financeiro, para que um envio lento não bloqueie a expiração de reservas ou a conciliação. Cada email mantém payload e `Idempotency-Key` estáveis; são no máximo cinco tentativas, separadas por 30, 60, 120 e 300 segundos, respeitando `Retry-After` e o vencimento do link. Erros permanentes encerram a tentativa com código seguro. Aceitação pela API do Resend não comprova entrega na caixa postal. O aviso de alteração de senha também passa pela fila.

A chave de cifragem é independente de `JWT_SECRET` e da chave do Resend. Gere 32 bytes aleatórios e configure sua representação hexadecimal fora do Git. Preserve a chave enquanto houver payloads pendentes cifrados com ela; uma troca sem drenagem impede decifrá-los. Após perda da chave, não restaure tokens ou senhas manualmente no banco: configure nova chave e oriente uma nova solicitação. O payload cifrado é removido ao concluir ou expirar; logs e diagnóstico usam apenas identificadores técnicos, estados e códigos seguros.

A limpeza executada pelo worker remove metadados de emails e recuperações sete dias após a expiração, respeitando os vínculos entre os registros. Registros dos limites são removidos quando o início de sua janela tem mais de dois dias. Essa retenção não prolonga a validade dos links nem mantém payloads após encerramento; o conteúdo cifrado é descartado antes, ao concluir, cancelar ou expirar o envio.

Os limites usam o IP remoto da conexão. Atrás de proxy, esse IP pode ser o do próprio proxy e compartilhar a cota entre clientes. Antes da publicação, valide a topologia e a política de proxy confiável; não habilite confiança indiscriminada em `Forwarded`/`X-Forwarded-For` para contornar limites. Solicitações têm limites por email e IP descritos no [contrato](06_API.md#recuperação-de-senha).

Domínio/remetente, DNS e entrega real ainda exigem o [roteiro Resend](homologacao.md#resend--recuperação-de-senha). Mantenha rastreamento de cliques e aberturas desativado para esses emails e verifique a chegada do link sem reescrita pelo provedor. O carrinho e as tentativas pendentes de checkout devem continuar armazenados após a limpeza da sessão; não apague `sessionStorage` inteiro para lidar com um JWT revogado.

## Tarefas e diagnóstico

O volume `MEDIA_DIR` contém os originais e os subdiretórios `detalhes/` e `miniaturas/`. Novos uploads são reencodados com até 1200 px/5 MiB e miniaturas até 480 px/1 MiB; PNGs antigos têm derivados gerados sob demanda, sem sobrescrever o original. A instância limita a dois processamentos de imagem simultâneos, com espera de até 10 segundos; saturação retorna 503 `MIDIA_OCUPADA`. Leituras em cache usam streaming, ETag e Last-Modified. Preservar todo o volume no backup e permitir escrita nos subdiretórios.

Checkout guarda comando e chave em `sessionStorage` por comprador. Após resposta incerta, usar “Recuperar tentativa de pagamento” antes de iniciar outra compra. O registro antigo sem comprador só migra quando a API comprova propriedade do endereço; se essa prova não estiver disponível, o registro permanece e a interface orienta consultar Meus pedidos na conta de origem. Não apagar o armazenamento para contornar uma compra de resultado incerto.

`ConciliacaoJob` executa, por padrão, a cada 30 segundos (`loja.conciliacao-ms`). Expira reservas, processa eventos persistidos e retoma tentativas de criação/pagamento/reembolso. Eventos têm tentativas, próxima execução e código seguro de falha; falhas de tentativas são rotacionadas para não bloquear as posteriores.

| Sintoma | Verificação segura |
| --- | --- |
| Frete/pagamento indisponível | Configuração, conectividade e validade de credenciais; consultar o roteiro de homologação |
| Recuperação retorna `503` | Chave Resend, remetente, chave AES e `FRONTEND_URL`; não enviar credenciais ao frontend |
| Email de recuperação não chegou | Estado/código seguro da fila, validade, domínio/DNS e registros de entrega no Resend; `202` não comprova envio |
| Link inválido ou expirado | Reabrir o link completo do email ou solicitar outro; link vence em 30 minutos e todos os anteriores são invalidados após uma troca |
| Recuperação retorna `429` | Aguardar a janela do limite e conferir o IP remoto/topologia do proxy; não liberar headers arbitrários |
| Pedido permanece pendente | Tentativa/evento persistido, execução do job, referência e consulta ao provedor |
| Pagamento em revisão | Capacidade/estoque e cancelamento prévio; resolver por reembolso administrativo quando aplicável |
| Cotação rejeitada | Expiração, endereço/carrinho alterado, preço/prazo externo alterado; recalcular |
| Aplicação não inicia com schema incompatível | Histórico Flyway, migrations e banco escolhido; nunca habilitar reset/baseline para contornar |
| Migração bloqueada por `CPF_MIGRACAO_INVALIDO`/`CPF_MIGRACAO_COLISAO` | Preservar banco, fazer backup e resolver os documentos por procedimento administrativo autorizado; reaplicar V5 sem reset/baseline. Ver [banco e concorrência](05_BANCO_E_CONCORRENCIA.md). |
| Imagens ausentes | Volume e permissões de `MEDIA_DIR`, configuração da URL e backup |

Actuator expõe `health` sem detalhes; não existe painel operacional dedicado de filas nesta versão. Inspeção administrativa do banco deve ser somente leitura, sem exportar dados pessoais ou segredos. Não corrigir pagamento alterando status diretamente no SQL.

## Preparação para Linux/Hermes

Publicação não foi realizada por esta documentação. Antes de autorizar o go-live:

1. Homologar Mercado Pago/Correios e Resend e registrar [os cenários exigidos](homologacao.md).
2. Provisionar Java 21, PostgreSQL 18 e volume persistente de mídia; configurar segredos fora do repositório.
3. Executar build/testes e validar o artefato em Linux. Servir Angular com fallback para `index.html`, encaminhar `/api` à API e disponibilizar HTTPS.
4. Configurar origens, URL do frontend, webhook HTTPS `/api/webhooks/mercadopago`, recebedor e ambiente financeiro corretos.
5. Aplicar Flyway de forma coordenada antes de ampliar réplicas. Validar comportamento dos jobs/locks com a topologia efetiva.
6. Fazer backup de banco e mídia e ensaiar restauração em ambiente isolado. Documentar responsável, retenção, monitoramento e procedimento de retorno antes da publicação.
7. Conferir feriados, medidas já embaladas, serviços de frete, processamento de pedidos e reembolsos em revisão.

Testes em macOS não validam a imagem ou o host Linux. Não declarar Docker, réplicas, restore, domínio, HTTPS ou Hermes aprovados sem execução documentada. Uma futura publicação exige autorização específica; nenhum comando desta página publica automaticamente.
