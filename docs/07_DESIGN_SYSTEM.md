# Design system

## Identidade e tokens

A Loja 3D abre em tema claro na primeira visita. Nesse tema, usa branco e cinza claro nas superfícies, grafite para texto e azul `#2359c4` na marca e nas ações principais. No tema escuro, as superfícies são grafite e os tons de azul distinguem links, foco e ações. As fotografias das peças conservam suas cores em ambos os temas. Usar tipografia de sistema, bordas discretas, espaçamento consistente e sombras sutis. A referência de varejo orienta clareza e hierarquia; não reutilizar marca, fotografias ou elementos proprietários de terceiros.

O botão de lua ou sol ao lado de Minha conta alterna o tema em todas as telas, inclusive na gestão e antes do login. Seu nome acessível anuncia a próxima ação. A escolha fica no navegador em `localStorage`, na chave `loja-tema`, acompanha as abas abertas na mesma origem e é aplicada antes da primeira pintura. Com o armazenamento indisponível, o botão continua funcionando na aba atual.

Definir cores, espaçamento, tipografia, raios, sombras e foco nos tokens do frontend. A loja e o Angular Material usam paletas explícitas em `:root` e `:root[data-tema='escuro']` para manter superfícies e foco visíveis nos navegadores que ainda não interpretam `light-dark()`. Estilos globais ficam restritos à base, tokens e utilitários explícitos; evitar seletores genéricos de `nav`, `section`, `button` ou `form` que alterem outras telas.

Os tokens estruturais incluem `--radius: 8px`, `--radius-lg: 16px` e `--header-height: 76px`; componentes devem consumi-los em vez de repetir números. Ajustes responsivos não devem depender de uma altura fixa quando a busca ocupar a segunda linha.

Estados de sucesso, atenção e erro usam texto e/ou ícone além de cor. Medir contraste: pelo menos 4,5:1 para texto comum e 3:1 para texto grande e elementos essenciais. O azul principal sobre branco não dispensa verificar variantes desabilitadas, placeholders e fundos suaves.

## Shell e navegação

| Contexto | Composição |
| --- | --- |
| Desktop, largura a partir de 1024 px | Marca à esquerda, busca central e Minha conta/Suporte/Carrinho à direita |
| Vitrine e detalhe no desktop | Famílias à esquerda em coluna de 240 px e conteúdo flexível |
| Abaixo de 1024 px | Busca em linha própria; botão abre painel sobreposto de famílias |
| Carrinho, checkout e conta | Conteúdo utiliza a largura disponível, com cabeçalho comum |
| Administração | Painel de pendências, catálogo e estoque, pedidos e produção. O cabeçalho oferece conta e retorno à loja. |

O menu de famílias mostra “Todos os produtos”, apenas famílias retornadas pelo catálogo público e seleção destacada. Cabeçalho, lateral e catálogo reutilizam a mesma leitura de famílias. Em Minha conta ficam perfil, pedidos e saída; Administrar aparece somente para ADMIN. Suporte leva a `/ajuda`.

O painel móvel tem título e botão de fechar, mantém o foco dentro enquanto aberto e fecha por Escape, seleção ou botão. Ao fechar, restaura o foco no acionador. O fundo não deve aceitar interação inadvertida. Verificar painel após navegação e mudança de viewport.

## Componentes compartilhados

Botões, campos, cartões de produto, badges, breadcrumbs, paginação, alertas, diálogos e estados de carregamento/vazio/erro seguem a mesma linguagem. Reaproveitar Angular Material/CDK, incluindo foco e diálogos existentes. Usar SVG para ícones; texto visível é preferível em ações principais.

Cada componente precisa preservar semântica nativa: links navegam, botões executam ações, campos têm labels, erros têm associação com o campo e regiões de atualização usam anúncio acessível quando necessário. Não depender de hover para ações essenciais.

## Catálogo e produto

- A página inicial abre na grade. No celular de 390 × 844, o primeiro cartão mostra imagem, nome e preço na primeira tela. A abertura curta aparece apenas na entrada sem filtros. Imagens usam proporção consistente e contenção para não cortar peças.
- Cartões e seletores da galeria usam `Api.image(url, 'miniatura')` (`?tamanho=miniatura`, até 480 px e 1 MiB). A imagem principal usa o detalhe (até 1200 px e 5 MiB). O backend preserva proporção e transparência, sem ampliar imagens menores; PNGs antigos ganham derivadas sob demanda.
- Sem imagem, mostrar “Imagem não disponível”. Falha de carregamento da imagem deve resultar no mesmo placeholder neutro.
- Mostrar a menor oferta comprável na modalidade selecionada. Usar “A partir de” quando as opções compráveis tiverem preços diferentes. Na ausência da foto geral, tentar a miniatura de uma opção correspondente. Produto sem SKU vendável não apresenta uma compra aparentemente disponível.
- A galeria ampliada aceita toque e teclado. Escape fecha a ampliação e devolve o foco ao acionador.
- A troca de opção começa na primeira foto da própria galeria e atualiza as medidas reais quando cadastradas. Usar a galeria geral para SKUs sem fotos. O editor oferece upload, reordenação e remoção nas duas galerias.
- Oferecer compartilhamento da variação selecionada e cópia do link. Se a área de transferência estiver indisponível, exibir o endereço para cópia manual. Ao abrir uma opção esgotada, preservar a seleção e apresentar a disponibilidade; uma opção retirada exige nova escolha.
- Na ficha, aceitar o CEP com oito dígitos ou máscara e apresentar separadamente valor, preparação, transporte e data estimada. Mudar CEP, opção ou quantidade limpa o resultado anterior.
- Mostrar material, cor, tamanho, disponibilidade e prazo de produção. Não substituir modalidade quando o estoque acabar.
- Busca, família, modalidade, disponibilidade, ordenação por nome e página ficam na URL. Alterar o critério volta à página inicial. Histórico e recarga restauram a consulta.
- Cancelar requisição anterior quando os filtros mudarem. Diferenciar catálogo vazio, filtro sem resultado, falha de carregamento e carregamento em andamento.

## Compra, conta e administração

Checkout organiza itens, endereço, entrega e pagamento em blocos identificados; o resumo permanece visível no desktop sem cobrir o formulário. Em telas pequenas, os blocos seguem ordem de leitura linear. Alterar carrinho/endereço invalida a oferta selecionada; solicitar nova cotação com explicação clara.

No carrinho autenticado, oferecer edição de CPF e telefone quando incompletos, além de cadastro e edição do endereço sem mudar de rota. Selecionar o endereço salvo e pedir nova cotação. A retomada de uma tentativa enviada preserva o comando original e tem prioridade sobre a edição.

O carrinho mostra a opção escolhida, seu preço unitário e subtotal. O link do item reabre a mesma variação. O resumo dá acesso à etapa pendente. O comprador pode reduzir um carrinho antigo com mais de 30 variações antes de cotar ou iniciar uma nova compra.

Minha conta destaca o último pedido e orienta o próximo passo. Os formulários de perfil e endereço aceitam CPF, telefone e CEP com ou sem máscara. O detalhe do pedido permite copiar o rastreamento quando cadastrado.

Em `/admin`, as contagens abrem listas de produção, expedição e análise, inclusive com pendências de dias anteriores. O catálogo administrativo fica em `/admin/catalogo` e permite expandir as variações de cada peça. Filtros e página acompanham o retorno do detalhe.

Perfil, endereços, pedidos e administração compartilham títulos, campos e estados. Pedido mostra pagamento, produção e entrega separadamente. Preservar confirmações de ações administrativas, autorização e regras do backend.

Durante a gravação de produto, Cancelar, Escape e clique no fundo do diálogo ficam desativados; falha libera o formulário e sucesso atualiza a lista. Conflito de versão exige recarregar o produto antes de editar novamente. O detalhe do pedido mostra `expiraEm` somente quando o pagamento está pendente, a reserva está ativa e a data ainda é futura. A ajuda não fixa um prazo de 30 minutos, pois a reserva é configurável.

Página inexistente e acesso negado têm mensagens e destinos distintos. Cada rota atualiza o título da página. A ajuda descreve apenas a operação existente e não anuncia canais ou compromissos comerciais indefinidos.

## Aceite visual e acessível

Inspecionar desktop 1440 × 1000, tablet, celular 390 × 844 e zoom de 200%. Não permitir overflow horizontal da página ou conteúdo essencial cortado. Tabelas largas podem ter rolagem local identificada. O foco precisa permanecer visível, ordem de tabulação deve acompanhar a leitura e movimentos devem respeitar `prefers-reduced-motion`.

Usar [os cenários de navegador](08_TESTES.md) junto com inspeção visual. Build e testes unitários não comprovam por si só layout, teclado, foco ou contraste.
