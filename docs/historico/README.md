# Histórico e evidências

Os documentos abaixo foram preservados em seus caminhos originais. Suas datas, versões, comandos e contagens pertencem à execução descrita; não comprovam a versão atual nem a disponibilidade atual dos processos.

| Registro | Recorte |
| --- | --- |
| [Modo escuro de 02/12/2026](2026-12-02-modo-escuro.md) | Preferência de tema, primeira pintura, contraste e navegação |
| [Redesign de 01/12/2026](2026-12-01-redesign-frontend.md) | Vitrine, carrinho, conta e gestão, com validação em navegador e zoom real |
| [Compra e divulgação de 01/12/2026](2026-12-01-compra-e-divulgacao.md) | Galeria e medidas por variação, frete por CEP, compartilhamento e checkout no carrinho |
| [Monorepo de 06/11/2026](2026-11-06-monorepo.md) | Reorganização preservando arquivos e histórico; 112 testes Java, 67 Angular e 26 Playwright |
| [Recuperação de senha de 06/11/2026](2026-11-06-recuperacao-senha.md) | Resend, V6, revogação de sessões; 112 testes Java, 67 Angular e 26 Playwright; envio real pendente |
| [Correções de 20/10/2026](2026-10-20-correcao-auditoria.md) | Oito achados resolvidos, 60 testes Java, 49 Angular e 18 Playwright; migrações V4/V5 e contratos atualizados |
| [Design system de 20/10/2026](2026-10-20-design-system.md) | Interface, documentação, 26 testes de backend, 26 de frontend e 18 de navegador |
| [Revisão de 08/10/2026](../revisao-backend-2026-10-08.md) | CRUD anterior, falhas e reproduções da base `05a31b4` com alterações locais |
| [Plano de retomada de 10/10/2026](../plano-retomada-loja-3d.md) | Decisões e autorização daquela passagem; não é contrato atual |
| [Migração de contratos](../migracao-contratos.md) | Substituições do CRUD pela Loja 3D e arquivo de consumidores antigos |
| [Validação de 09/10/2026](../testes-frontend.md) | Execução local registrada; fixtures não equivalem a homologação |
| [Evidências estruturadas anteriores](../evidencias/validacao.json) | Resultado guardado daquela validação |
| [Reproduções de 08/10/2026](../auditoria/resultados-2026-10-08.json) | Cenários da auditoria anterior, inclusive falhas esperadas |

Não executar scripts antigos contra dados reais: eles criam e alteram fixtures e podem esperar contratos removidos. Para repetir as verificações atuais, seguir [Testes](../08_TESTES.md).

Novos registros usam nome `AAAA-MM-DD-assunto.md`, identificam base/diff e ambiente e distinguem: inspeção estática, teste unitário, teste PostgreSQL, navegador com fixture, homologação externa e produção. Não registrar senhas, JWTs, tokens, CPF ou endereço reais.

- [20/10/2026 — auditoria de segurança, integridade, desempenho e usabilidade](2026-10-20-auditoria-projeto.md): achados reproduzidos, limpeza de resíduos e correção OpenAPI.
