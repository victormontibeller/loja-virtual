# Recuperação de senha — 06/11/2026

Implementação local sobre a base `9410132886ecbd3fa65dee127eb9b0e909cae7a6`, na branch `codex/loja-3d-backend`, com alterações ainda não commitadas. Frontend em `../loja-virtual-web`, sem repositório Git próprio. Nenhuma publicação ou envio real de email foi realizado.

## Entrega

Recuperação para clientes e administradores por link de uso único, válido por 30 minutos, com confirmação da senha e revogação das sessões anteriores. A V6 adiciona os registros sem alterar contas existentes. Solicitação neutra, limites por email/IP, token armazenado como hash e payload temporário AES-GCM protegem o fluxo. O envio Resend usa fila persistida, idempotência, lease e retries, com agendador separado da conciliação financeira.

As telas removem o token do fragmento imediatamente, conservam-no somente em memória e preservam carrinho/tentativas de checkout ao encerrar a sessão. O teste de navegador identificou e motivou a correção do atalho de conteúdo, que voltava à raiz ao ser usado na redefinição. API, OpenAPI, Insomnia, tipos Angular e documentação normativa foram atualizados juntos.

## Validação executada

Ambiente: macOS, Java 21.0.9, PostgreSQL 18.4, Node 24.21.0 e Angular 21.2.25. Cluster PostgreSQL temporário e exclusivo na porta 55436; bancos separados `loja_reset_test` e `loja_reset_e2e`. API de fixture na porta 8082 e frontend de navegador em 4201. Nenhum banco de desenvolvimento ou produção foi alterado.

| Verificação | Resultado |
| --- | --- |
| `./mvnw -o -Dloja.openapi-export=docs/openapi.json package`, com Java 21 e `TEST_DB_*` para banco exclusivo | 112 testes, zero falhas/erros/pulados; JAR gerado |
| Reexecução dirigida de `RecuperacaoSenhaTest,EmailFilaTest`, após ajustar os relógios das fixtures | 20 testes aprovados; evita dependência da data civil e arredondamento de timestamps |
| Migração V5 → V6 em schema efêmero próprio | Conta administrativa legada, senha e papel preservados; versão de sessão inicial zero |
| Testes Angular | 67 testes aprovados em 10 arquivos |
| Build Angular de produção | Aprovado |
| Playwright/Chrome em desktop e celular | 26 cenários aprovados, incluindo oito cenários de recuperação |
| Inspeção visual das telas de solicitação e redefinição | Desktop e celular, sem corte ou sobreposição observados |
| Inspeção do JAR | V6/adaptador presentes; `E2eApplication` e fixtures de teste ausentes |
| Contratos e alterações | OpenAPI regenerado, coleção Insomnia válida e `git diff --check` sem erros |

Testes de backend exercitam consumo simultâneo do mesmo token e de tokens diferentes, ADMIN sem cliente, revogação de JWTs/compatibilidade legada, corrida com login, UTF-8, expiração, limites, HTTP fora de transações, retries estáveis, retomada de lease e isolamento dos agendadores. O Resend foi validado somente contra respostas HTTP controladas em loopback.

As dependências originais do frontend estavam parcialmente sem conteúdo local no OneDrive. A validação usou uma cópia temporária com instalação offline pelo lockfile. Comparação de 61 arquivos de `src`, `public` e `e2e` confirmou igualdade com a pasta real; os onze arquivos alterados têm hashes registrados. A primeira execução de navegador detectou o defeito do atalho; os resultados da tabela são da execução final após sua correção.

## Evidências e limites

[Resultados, comandos e hashes](../evidencias/recuperacao-senha-2026-11-06/validacao.json), [suítes Java](../evidencias/recuperacao-senha-2026-11-06/testes-backend.json) e [validação do frontend](../evidencias/recuperacao-senha-2026-11-06/evidencias-frontend.json) registram esta execução. Capturas das quatro telas estão na mesma pasta.

Domínio/remetente, DNS, credenciais Resend, entrega em caixa postal e HTTPS público ainda não foram homologados. Configuração ausente retorna 503; a aplicação normal não simula envio. As novas chamadas de recuperação no Playwright usam respostas controladas; a integração transacional é comprovada separadamente nos testes PostgreSQL. Não foram validados Docker, Linux/Hermes ou publicação. Seguir o [roteiro Resend](../homologacao.md#resend--recuperação-de-senha) antes de habilitar o envio real.
