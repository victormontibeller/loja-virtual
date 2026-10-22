# Design system

## Identidade e tokens

A Loja 3D usa branco e cinza claro nas superfícies, grafite para texto e azul `#2359c4` na marca e nas ações principais. Usar tipografia de sistema, bordas discretas, espaçamento consistente e sombras sutis. A referência de varejo orienta clareza e hierarquia; não reutilizar marca, fotografias ou elementos proprietários de terceiros.

Definir cores, espaçamento, tipografia, raios, sombras e foco nos tokens do frontend. Componentes e tema Material consomem esses tokens. Estilos globais ficam restritos à base, tokens e utilitários explícitos; evitar seletores genéricos de `nav`, `section`, `button` ou `form` que alterem outras telas.

Os tokens estruturais incluem `--radius: 8px`, `--radius-lg: 16px` e `--header-height: 88px`; componentes devem consumi-los em vez de repetir números. Ajustes responsivos não devem depender de uma altura fixa quando a busca ocupar a segunda linha.

Estados de sucesso, atenção e erro usam texto e/ou ícone além de cor. Medir contraste: pelo menos 4,5:1 para texto comum e 3:1 para texto grande e elementos essenciais. O azul principal sobre branco não dispensa verificar variantes desabilitadas, placeholders e fundos suaves.

## Shell e navegação

| Contexto | Composição |
| --- | --- |
| Desktop, largura a partir de 1024 px | Marca à esquerda, busca central e Minha conta/Suporte/Carrinho à direita |
| Vitrine e detalhe no desktop | Famílias à esquerda em coluna de 240 px e conteúdo flexível |
| Abaixo de 1024 px | Busca em linha própria; botão abre painel sobreposto de famílias |
| Carrinho, checkout e conta | Conteúdo utiliza a largura disponível, com cabeçalho comum |
| Administração | Navegação própria para Catálogo, Pedidos e Produção |

O menu de famílias mostra “Todos os produtos”, apenas famílias retornadas pelo catálogo público e seleção destacada. Cabeçalho, lateral e catálogo reutilizam a mesma leitura de famílias. Em Minha conta ficam perfil, pedidos e saída; Administrar aparece somente para ADMIN. Suporte leva a `/ajuda`.

O painel móvel tem título e botão de fechar, mantém o foco dentro enquanto aberto e fecha por Escape, seleção ou botão. Ao fechar, restaura o foco no acionador. O fundo não deve aceitar interação inadvertida. Verificar painel após navegação e mudança de viewport.

## Componentes compartilhados

Botões, campos, cartões de produto, badges, breadcrumbs, paginação, alertas, diálogos e estados de carregamento/vazio/erro seguem a mesma linguagem. Reaproveitar Angular Material/CDK, incluindo foco e diálogos existentes. Usar SVG para ícones; texto visível é preferível em ações principais.

Cada componente precisa preservar semântica nativa: links navegam, botões executam ações, campos têm labels, erros têm associação com o campo e regiões de atualização usam anúncio acessível quando necessário. Não depender de hover para ações essenciais.

## Catálogo e produto

- Priorizar a grade de produtos, com abertura promocional compacta. Imagens usam proporção consistente e contenção para não cortar peças.
- Cartões e seletores da galeria usam `Api.image(url, 'miniatura')` (`?tamanho=miniatura`, até 480 px e 1 MiB). A imagem principal usa o detalhe (até 1200 px e 5 MiB). O backend preserva proporção e transparência, sem ampliar imagens menores; PNGs antigos ganham derivadas sob demanda.
- Sem imagem, mostrar “Imagem não disponível”. Falha de carregamento da imagem deve resultar no mesmo placeholder neutro.
- Preço acompanha a modalidade; usar “A partir de” quando opções tiverem preços diferentes. Produto sem SKU vendável não apresenta uma compra aparentemente disponível.
- Mostrar material, cor, tamanho, disponibilidade e prazo de produção. Não substituir modalidade quando o estoque acabar.
- Busca, família e página vivem na URL `/?busca=...&familiaId=...&page=...`. Ao trocar busca/família, retornar à primeira página; histórico e recarga restauram filtros.
- Cancelar requisição anterior quando os filtros mudarem. Diferenciar catálogo vazio, filtro sem resultado, falha de carregamento e carregamento em andamento.

## Compra, conta e administração

Checkout organiza itens, endereço, entrega e pagamento em blocos identificados; o resumo permanece visível no desktop sem cobrir o formulário. Em telas pequenas, os blocos seguem ordem de leitura linear. Alterar carrinho/endereço invalida a oferta selecionada; solicitar nova cotação com explicação clara.

Perfil, endereços, pedidos e administração compartilham títulos, campos e estados. Pedido mostra pagamento, produção e entrega separadamente. Preservar confirmações de ações administrativas, autorização e regras do backend.

Durante a gravação de produto, Cancelar, Escape e clique no fundo do diálogo ficam desativados; falha libera o formulário e sucesso atualiza a lista. Conflito de versão exige recarregar o produto antes de editar novamente. O detalhe do pedido mostra `expiraEm` somente quando o pagamento está pendente, a reserva está ativa e a data ainda é futura. A ajuda não fixa um prazo de 30 minutos, pois a reserva é configurável.

Página inexistente e acesso negado têm mensagens e destinos distintos. Cada rota atualiza o título da página. A ajuda descreve apenas a operação existente e não anuncia canais ou compromissos comerciais indefinidos.

## Aceite visual e acessível

Inspecionar desktop 1440 × 1000, tablet, celular 390 × 844 e zoom de 200%. Não permitir overflow horizontal da página ou conteúdo essencial cortado. Tabelas largas podem ter rolagem local identificada. O foco precisa permanecer visível, ordem de tabulação deve acompanhar a leitura e movimentos devem respeitar `prefers-reduced-motion`.

Usar [os cenários de navegador](08_TESTES.md) junto com inspeção visual. Build e testes unitários não comprovam por si só layout, teclado, foco ou contraste.
