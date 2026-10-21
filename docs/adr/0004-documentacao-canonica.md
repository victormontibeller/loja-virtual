# ADR 0004 — Regras canônicas separadas de histórico

Data: 20/10/2026. Status: aceita. Origem: organização documental solicitada com referência ao schools.

## Contexto

README, instruções antigas para agentes, auditorias e planos anteriores traziam versões, comandos e regras conflitantes. Relatos de processos locais e bancos temporários podem ser confundidos com configuração atual.

## Decisão

Manter README curto e índice normativo em `docs/README.md`. Separar produto, arquitetura, engenharia, segurança, banco/concorrência, API, design system, testes, operação e critérios de conclusão. Registrar decisões em ADRs e validações datadas como histórico.

Preservar documentos/evidências anteriores no caminho original com aviso de contexto e link para as regras atuais. AGENTS e instruções de ferramentas apontam para fontes canônicas, sem duplicar políticas antigas. Roteiro de homologação continua próprio e pendente até evidência externa.

## Consequências

Mudanças de comportamento atualizam a fonte responsável. Um relatório antigo continua auditável e não vira prova de execução atual. O modelo do schools é organizacional; regras específicas de Django, multitenancy ou reset não são copiadas.
