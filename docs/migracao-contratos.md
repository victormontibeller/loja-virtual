# Migração de contratos

> **Histórico da migração para Loja 3D.** Este relato preserva as substituições do CRUD anterior; não constitui nova validação. Regras e contratos vigentes estão no [índice normativo](README.md).

Mudança intencional e incompatível com o CRUD inicial; usar banco novo. Nenhum reset/migração destrutiva foi aplicado ao banco anterior.

Removidos da aplicação: CRUD público/global de clientes e endereços; cadastro com `clienteId`; DTOs únicos de entrada/saída; pedidos aceitando produto/preço do cliente; registro de pagamento local aprovado; estorno exclusivamente local; enum único de status do pedido e pagamento; perfil H2 e atualização automática de esquema.

Substituições: recursos próprios em `/me`, operações administrativas em `/admin`, catálogo Produto + SKU, checkout idempotente com cotações e reservas, adaptadores externos e estados independentes. Imagens persistem fora do JAR. Erros públicos seguros e listas vazias 200.

Preservados: arquitetura em camadas, entidades Cliente/Endereco/Familia/Usuario, autenticação JWT e componentes/formulários Angular aproveitáveis. O diálogo de produto foi adaptado a SKU/imagens; o frontend antigo sem Git foi arquivado reversivelmente em `../loja-virtual-web/legacy/`, com backup integral anterior à implementação. Arquivos antigos não estão nas rotas/build atuais.

As alterações preexistentes em SecurityConfig, EnderecoRepository, Insomnia e documentos de auditoria foram consideradas, sem reset de Git ou publicação. A auditoria histórica em `docs/revisao-backend-2026-10-08.md` descreve o estado anterior.
