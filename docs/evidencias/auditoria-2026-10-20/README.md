# Evidências da auditoria — 20/10/2026

Ver [relatório consolidado](../../historico/2026-10-20-auditoria-projeto.md). `resultados.json` reúne resultados e limites; `alteracoes.json` registra arquivos alterados/removidos nesta auditoria, com hashes quando disponíveis. Logs são locais e não contêm credenciais de produção.

## Verificações de aceite

- [Backend final](backend-final.log): `./mvnw -Dloja.openapi-export=/private/tmp/loja3d-openapi-audit.json clean package`, Java 21 e banco PostgreSQL exclusivo via `TEST_DB_URL/USERNAME/PASSWORD`.
- [Angular final](frontend-final.log): `npm test -- --watch=false`, Node 24.
- [Build final](build-final.log): `NG_BUILD_MAX_WORKERS=2 npm run build`.
- [Navegador final](e2e-final.log): `E2E_CHROME=1 npm run e2e`, com administrador fictício por ambiente; seguir [08_TESTES](../../08_TESTES.md).

## Reprodução dos defeitos

As fontes em `reproducoes/` são evidências executáveis do código auditado. **Não são testes de aceite: suas assertivas confirmam os defeitos.** Depois de corrigi-los, criar regressões permanentes que afirmem o comportamento desejado. Não colocar essas fontes em `src/main` nem no JAR.

### Java / PostgreSQL

Usar uma cópia de trabalho do backend atual com Java 21 e um banco PostgreSQL 18 exclusivo para testes. Definir `TEST_DB_URL`, `TEST_DB_USERNAME` e `TEST_DB_PASSWORD`; não apontar para desenvolvimento compartilhado ou produção. Copiar os dois arquivos abaixo para `src/test/java/com/loja/virtual/` nessa cópia, verificando antes que não existam arquivos com os mesmos nomes:

- [AuditoriaIntegridadeTest.java](reproducoes/AuditoriaIntegridadeTest.java)
- [AuditoriaSegurancaTest.java](reproducoes/AuditoriaSegurancaTest.java)

Executar na cópia:

```sh
./mvnw '-Dtest=AuditoriaIntegridadeTest#probe*,AuditoriaSegurancaTest' test
```

A reprodução reutiliza fixtures e auxiliares de `LojaFluxosTest`; não substitui seu código. Os dados são sintéticos e isolados por IDs únicos. Resultado observado: cinco probes passaram, imprimindo linhas `AUDIT`; ver [log](reproducoes-backend.log). Remover somente as duas fontes copiadas da árvore de testes ao terminar a reprodução.

### Angular

Seguir as [instruções da cópia temporária](reproducoes/frontend/README.md). O [patch de checkout](reproducoes/frontend/checkout-probe.patch) adiciona só o cenário novo aos testes existentes; o [probe administrativo](reproducoes/frontend/admin.audit.spec.ts) usa MatDialog real com HTTP controlado. Não mutam a API nem o banco.

### Mídia

Após `./mvnw clean package`, na raiz do backend e usando Java 21:

```sh
audit_media_libs="$(mktemp -d)"
unzip -q -j target/loja-virtual-0.0.1-SNAPSHOT.jar 'BOOT-INF/lib/*' -d "$audit_media_libs/lib"
java --class-path "target/classes:$audit_media_libs/lib/*" \
  docs/evidencias/auditoria-2026-10-20/reproducoes/MediaAuditProbe.java
```

O probe chama o pipeline de mídia com arquivo sintético, usa diretório temporário próprio e dispensa apenas a autenticação do administrador para isolar a transformação. Não demonstra bypass de autenticação. [Resultado observado](media.log): JPEG 1.763.283 bytes → PNG 36.223.093 bytes.
