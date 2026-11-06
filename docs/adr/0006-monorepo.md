# ADR 0006 — Backend, frontend e documentação no mesmo repositório

- Data: 06/11/2026
- Status: aceita

## Contexto

A Loja 3D é um único produto com API Spring Boot e interface Angular. Mudanças de contrato exigem evolução conjunta de DTOs, OpenAPI, coleção Insomnia, tipos Angular e testes. O backend estava na raiz deste repositório e o frontend na pasta irmã `../loja-virtual-web`. O frontend ainda não tinha repositório Git próprio; seus arquivos passam a ser versionados nesta reorganização. Manter repositórios separados exigiria coordenar essas entregas e suas versões entre dois históricos.

O responsável pelo projeto escolheu manter as duas aplicações no mesmo repositório, preservando todos os arquivos e o histórico existente.

## Decisão

Organizar o repositório em `backend/`, `frontend/` e `docs/`. O backend conserva seu projeto Maven e o frontend, seu projeto Angular, com dependências, comandos e builds próprios. README, instruções compartilhadas, configuração Git e automações do repositório permanecem na raiz. Não há mudança de contrato, comportamento, migrações já aplicadas ou versões de dependências decorrente desta organização.

| Caminho anterior | Caminho no monorepo |
| --- | --- |
| `src/`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/` | Dentro de `backend/`, com os mesmos nomes |
| `compose.yaml`, `.env.example` e `.env` local | Dentro de `backend/` |
| `scripts/` e `insomnia/` | `backend/scripts/` e `backend/insomnia/` |
| `var/`, `target/` e configuração local da IDE | Dentro de `backend/` |
| Pasta irmã `../loja-virtual-web/` | `frontend/`, incluindo arquivos legados e backups preservados |
| `docs/` e seus relatos/evidências | `docs/`, sem mudança de localização |
| `.git/` e commits existentes | Na raiz do mesmo repositório, sem reescrita |

Arquivos locais, mídia, configuração e artefatos gerados são preservados durante a mudança de diretório. Preservação local não significa inclusão de segredos, dependências instaladas ou resultados de build no Git; esses arquivos continuam sujeitos às regras de exclusão. O frontend legado permanece fora do build ativo.

Maven, Compose e carregamento de `.env` são executados em `backend/`; npm e Playwright, em `frontend/`. Da raiz, o script local é chamado por `bash backend/scripts/dev-local.sh <ação>` e resolve os dois projetos pela sua localização. A exportação OpenAPI parte de `backend/` e grava `../docs/openapi.json`.

O Compose mantém explicitamente o nome de projeto `loja-virtual`, evitando que a nova pasta altere a identidade dos recursos existentes. A reorganização não exige apagar banco, recriar volumes ou reinicializar clusters. O diretório padrão de mídia continua relativo ao processo do backend, em `backend/var/media`.

## Consequências

Uma entrega pode atualizar backend, frontend, testes e documentação em um único commit. Os projetos continuam podendo ser construídos e implantados separadamente. Não há publicação automática associada à reorganização.

O histórico Git anterior permanece alcançável. Arquivos movidos podem ser acompanhados com a detecção de renomeações do Git e `git log --follow` sobre o novo caminho, sem rebase, reinicialização ou filtragem do histórico.

Documentos canônicos e comandos operacionais passam a usar os novos caminhos. Relatos e evidências históricos mantêm a narrativa, os caminhos e os comandos observados na época; apenas destinos de links para fontes foram corrigidos para continuar navegáveis. Esses registros não são reescritos para simular uma nova execução. A validação desta estrutura deve registrar resultados próprios de backend, frontend, contratos e caminhos, sem presumir aprovação a partir de testes anteriores.
