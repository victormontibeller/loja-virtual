# Segurança

## Acesso e identidade

O cadastro público cria usuário `USER` e cliente próprio na mesma transação, com email normalizado. Não aceitar `clienteId`, role ou associação de conta fornecida pelo comprador. Administradores são criados exclusivamente pelo bootstrap `ADMIN_EMAIL`/`ADMIN_PASSWORD`; contas existentes não têm senha ou role sobrescritos.

| Superfície | Controle |
| --- | --- |
| Catálogo público | Somente produtos/famílias ativos |
| Recuperação de senha | Solicitação pública neutra; redefinição exige token de uso único e limites de solicitações |
| `/me` e `/me/**` | Autenticação e propriedade no service |
| Cotação e checkout | Cliente autenticado, endereço próprio e preços oficiais |
| `/admin/**` | ADMIN no filtro HTTP e no service |
| Webhook | Assinatura/timestamp válidos e confirmação por consulta ao provedor |

Autenticação é stateless com Bearer JWT e BCrypt para senhas. O frontend armazena o token em `sessionStorage`, limpa a sessão ao sair e restringe seu envio à origem e caminho da API. Não enviar token a URLs de imagens ou pagamentos externos. Esconder o menu administrativo não substitui a autorização da API.

Cadastro exige 10–72 caracteres e, por limite do BCrypt, no máximo 72 bytes UTF-8. Login aplica o mesmo teto em bytes; bootstrap administrativo exige mínimo de 12 caracteres. Caracteres acentuados e emojis podem ocupar mais de um byte. Nunca truncar, normalizar ou alterar senhas para caber no limite. A API responde `400 SENHA_INVALIDA` com texto fixo quando o teto é excedido, antes de chamar o encoder/autenticador.

CSRF está desabilitado no modelo atual de Bearer sem cookie de autenticação; uma futura migração para cookies exige revisar esse desenho. CORS usa origens explícitas, configuradas por ambiente.

## Recuperação de senha

O destinatário é o email de login normalizado em `Usuario.username`, inclusive para ADMIN sem vínculo com cliente. Solicitar recuperação não altera senha, papel ou vínculo de cliente. A resposta `202` é neutra e não aguarda o Resend. Sem configuração, todos os emails recebem `503 RECUPERACAO_INDISPONIVEL`; falha de entrega posterior não muda a resposta nem revela existência da conta.

O token tem 32 bytes aleatórios, representação Base64url e validade de 30 minutos. A recuperação guarda somente seu SHA-256, com usuário, expiração e versão de sessão. A fila mantém o payload de envio temporariamente cifrado com AES-GCM e chave própria; apaga esse conteúdo ao concluir ou expirar. Tokens, senhas, destinatários, payloads e respostas brutas do provedor não entram em logs.

A troca trava usuário antes da recuperação e, na mesma transação, valida o token, grava BCrypt, consome a recuperação e incrementa a versão de sessão. Isso invalida todos os links anteriores e JWTs anteriores da conta. Pedir novo link preserva os anteriores até a primeira redefinição bem-sucedida, evitando que entregas fora de ordem inutilizem um link ainda válido. Tokens inválidos, expirados e já usados compartilham `400 RECUPERACAO_INVALIDA`.

JWTs novos carregam a versão de sessão, comparada com o usuário a cada requisição. JWT legado sem a versão equivale a zero somente enquanto a conta permanecer na versão zero. O login emite claims a partir do próprio principal cuja senha foi autenticada, sem reler uma versão mais recente após uma recuperação concorrente. Um login concorrente pode receber um token já revogado e deve ser repetido com a nova senha.

Limites persistidos permitem uma solicitação por minuto e cinco por hora por email, sempre com resposta neutra quando o limite do email é atingido. Por IP, solicitação permite vinte por hora e redefinição trinta por quinze minutos; excesso retorna `429 LIMITE_RECUPERACAO`. Usar o endereço remoto da conexão, sem aceitar `X-Forwarded-For` arbitrário. Esses controles limitam o fluxo de recuperação, sem bloquear a conta.

Links são construídos somente com `FRONTEND_URL`, com HTTPS em produção, e token no fragmento. O frontend lê o token uma vez, remove o fragmento imediatamente e mantém o segredo apenas em memória. O token segue exclusivamente no corpo do POST de redefinição; não vai para query string nem storage. Após a troca não há login automático. Um `401` de chamada autenticada limpa apenas a sessão cujo token originou a chamada, preservando carrinho e tentativa de checkout e sem apagar um login mais recente.

## Entradas e erros

Rejeitar campos desconhecidos, IDs de criação editáveis, valores calculados e elementos nulos em coleções. Atualizar perfil não substitui nem remove endereços. Responder 401/403 e demais erros no envelope comum, com UTF-8, código estável e texto seguro. Não refletir mensagem de exceção, SQL, credencial ou entrada arbitrária.

CPF informado deve ter dígitos verificadores válidos, em formato de 11 dígitos ou máscara completa. A API valida antes de remover a pontuação e persiste/retorna somente os 11 dígitos. A constraint de unicidade do PostgreSQL também arbitra atualizações concorrentes; uma conta diferente recebe `409 CONFLITO`, sem identificar o titular. CPF ausente permanece `null`.

Em logs e evidências, não incluir token, senha, CPF completo, endereço, segredo de webhook ou resposta externa crua. Usar IDs técnicos e códigos seguros quando necessário para diagnóstico.

O logger `org.hibernate.orm.jdbc.error` fica em `OFF`: detalhes de erros JDBC podem conter valores de parâmetros, inclusive CPF. O handler registra somente a classe da falha e responde o código seguro, sem mensagem/stacktrace SQL. Essa configuração preserva os demais logs de aplicação e de infraestrutura; não habilitar esse logger em ambientes com dados pessoais para diagnosticar conflitos. A regressão de unicidade concorrente verifica também a ausência de CPF na saída capturada.

## Pagamentos e segredos

Assinatura do webhook permite persistir o evento; aprovação depende de consultar Orders e comparar referência, recebedor, moeda, total e ambiente. Não aceitar aprovação no retorno do navegador. O reembolso integral permitido antes do envio também depende de consulta ao provedor.

Segredos ficam no ambiente do backend, fora do Git e do bundle Angular. `JWT_SECRET` em produção é obrigatório, com pelo menos 64 caracteres hexadecimais. A chave pública de dev/test serve somente a esses ambientes. Credenciais locais do Compose são exclusivamente de desenvolvimento.

Sem credenciais de frete/pagamento, a aplicação normal retorna indisponibilidade explícita; nunca gerar oferta ou aprovação fictícia. Provedores controlados existem somente em `backend/src/test` e o frontend E2E exibe aviso persistente de simulação.

## Publicação

HTTPS, origem CORS, URLs públicas de retorno/webhook, permissões de mídia e backups fazem parte do [roteiro operacional](09_OPERACAO.md). Swagger/OpenAPI são desabilitados pelo perfil `prod`. A [homologação](homologacao.md) continua pendente e precisa registrar evidência das contas e serviços efetivamente contratados.
