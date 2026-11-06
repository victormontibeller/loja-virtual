# Engenharia

## Fluxo de trabalho

1. Registrar base e alterações preexistentes antes de editar. Fazer triagem de segurança, integridade e desempenho na área afetada.
2. Identificar consumidores antes de substituir código. Preservar alterações alheias, backups e `frontend/legacy/`.
3. Implementar comportamento e regressões proporcionais ao risco. Não duplicar testes que apenas repetem a implementação.
4. Executar [os testes aplicáveis](08_TESTES.md), revisar o diff e atualizar documentos e contratos.
5. Entregar evidências, removidos e pendências. Commit, push e publicação não são automáticos.

## Backend

O projeto Maven e seus fontes ficam em `backend/`. Executar o Wrapper, o Compose e os comandos que carregam `.env` nesse diretório. A documentação compartilhada permanece em `docs/`, na raiz do repositório.

- Manter `controller → service → repository → model`, com records separados para entrada e saída e mapper estático sem acesso ao banco.
- Regras de preço, estoque, propriedade, idempotência e estados pertencem aos services.
- Exceções esperadas de negócio usam `OperacaoException` (incluindo `invalida`, `conflito` e `indisponivel`). Recurso solicitado ausente ou alheio usa nossa `EntityNotFoundException`; duplicidade de negócio usa `EntityDuplicatedException`. Ambas estendem `OperacaoException`, com códigos e mensagens fixos. Não lançar exceções Jakarta/JPA nem `IllegalArgumentException` para regras dos services.
- Cada `orElseThrow` deve declarar a exceção: recurso solicitado ausente é 404; usuário ausente após autenticação é 401; referência persistida quebrada, como tentativa sem pedido ou pedido sem SKU, é falha interna. Não mapear genericamente `NoSuchElementException` ou `IllegalArgumentException` para 404/400. No job, evento que desapareceu desde a listagem é ignorado sem interromper os demais.
- O advice mantém traduções seguras para exceções do framework (persistência, autenticação e validação), sem refletir suas mensagens técnicas. Exceções técnicas locais de parsing, imagem e configuração podem permanecer quando contidas no adaptador ou quando representam falha interna, em vez de regra de negócio.
- Usar `BigDecimal` em valores financeiros; preço e total de checkout nunca vêm do comprador.
- Validar `@RequestBody` com `@Valid`, rejeitar campos desconhecidos e validar elementos nulos das coleções.
- Usar anotações com nome curto e import explícito (`@Operation`, `@Schema`, `@NotNull` etc.); reservar o nome qualificado para conflitos reais entre tipos. Controllers e DTOs usam imports explícitos, sem curingas ou imports não utilizados.
- Toda restrição de entrada deve ter mensagem literal em PT-BR, específica para o campo e sem interpolar valores recebidos. A restrição compartilhada `@SenhaBcrypt` centraliza sua mensagem na própria anotação. Manter mensagens também nas restrições de elementos das coleções.
- Identidade e campos calculados de saída não são editáveis. Datas de criação não são reaproveitadas como campos de edição.
- Bibliotecas: Java 21, Spring Security 7, Jackson 3 (`tools.jackson` para databind), JJWT 0.12.6 e springdoc 3.1.1. Anotações Jackson seguem os imports compatíveis existentes.
- Chamadas externas ficam atrás de `PagamentoGateway` e `FreteGateway`. Falhas do provedor são traduzidas para códigos e mensagens seguros.
- Não alterar migrations já aplicadas para acomodar mudanças posteriores; acrescentar migration versionada e verificar em PostgreSQL.
- Nas listagens, paginar entidades antes de buscar associações em lote pelos IDs daquela página. Não paginar com fetch de coleções nem reunir múltiplas coleções no mesmo join. Desempatar a ordenação por ID e verificar orçamento constante de consultas em regressão PostgreSQL.

## Frontend

O projeto Angular fica em `frontend/`. Executar npm nesse diretório; os caminhos de código mencionados a seguir são relativos a `frontend/src/app/`.

- Usar componentes Angular por funcionalidade, extraindo a tela junto com sua migração. Evitar novas páginas monolíticas em `store/`.
- Compartilhar API, sessão, carrinho e leitura das famílias. Não repetir subscriptions de busca que permitam resposta antiga sobrescrever filtros novos.
- Manter os tipos da API explícitos. Não recalcular estados de negócio ou inferir aprovação pelo navegador.
- Tokens e componentes do [design system](07_DESIGN_SYSTEM.md) são a referência de apresentação. CSS de uma tela não deve atingir menus, formulários ou diálogos de outra.
- Reutilizar Angular Material/CDK onde já adotados, com a mesma tipografia e cores. Ícones SVG decorativos ficam ocultos da árvore acessível; ações sem texto precisam de nome acessível.
- Mensagens orientam a próxima ação do usuário e não mostram SQL, stack trace ou resposta crua de provedores.
- Persistir o comando completo e a chave de checkout antes do envio, associados ao comprador na sessão. Após resposta incerta, oferecer retomada da mesma tentativa e bloquear a criação de outra; uma nova cotação não deve apagar uma tentativa pendente.
- Enquanto uma gravação administrativa está em curso, impedir fechamento do diálogo por Cancelar, Escape ou backdrop. Após sucesso, atualizar a lista; após erro, manter os valores para revisão.

## Evolução e remoções

Uma substituição deve remover imports, rotas, estilos e serviços que tenham ficado sem consumidores no aplicativo ativo. O arquivo histórico `frontend/legacy/` permanece fora do build e não deve ser reativado.

Mudança de contrato exige atualizar DTOs, OpenAPI, coleção Insomnia e tipos Angular juntos. Documentar uma decisão arquitetural duradoura em ADR com contexto, alternativas, consequências e status. Não copiar políticas de reset ou compatibilidade do schools para o banco desta aplicação.

## Evidências

Uma suíte verde comprova seus cenários, não toda autorização, concorrência ou integração real. Reproduzir o caso de risco e adicionar regressão focada quando necessário. Informar exatamente o que rodou, em qual runtime/banco, e distinguir validação local de homologação externa e implantação Linux.
