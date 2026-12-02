# Redesign da vitrine, compra, conta e gestão

Em 01/12/2026, a validação local cobriu a árvore de trabalho sobre `36c0c5b`, incluindo as alterações de compra e divulgação que já estavam em desenvolvimento. O catálogo abre a loja. A administração abre nas pendências de produção, expedição e análise.

| Verificação | Ambiente | Resultado |
| --- | --- | --- |
| Backend, contratos e pacote | Java 21.0.9, PostgreSQL 18.4 exclusivo, Maven Wrapper com `clean package` e exportação OpenAPI | 124 testes aprovados. O JAR contém a V7 e exclui a fixture de navegador. |
| Testes Angular | Node 24.22.3, Angular 21.2.25, `npm test -- --watch=false` | 98 testes aprovados na pasta do projeto. |
| Build de produção | Mesma pasta, `npm run build` | Concluído dentro dos orçamentos. O pacote inicial mede 409,55 kB e a transferência inicial estimada é de 110,33 kB. |
| Jornadas de navegador | Playwright 1.64.1 com Chrome, desktop e celular emulado, `npm run e2e` | 26 cenários aprovados. A cópia de execução usou os fontes conferidos com o projeto, dependências do lockfile e uma base exclusiva para E2E. |
| Zoom do navegador | Chrome for Testing com perfil temporário e zoom nativo de 200% | A janela de 1280 px passou a ter 640 px CSS de largura. Vitrine, produto, carrinho, login, recuperação, ajuda e as quatro telas principais de gestão couberam sem rolagem horizontal da página. |

## Compra e operação

- No celular de 390 × 844, a primeira imagem ou indicação de foto ausente, o nome, o preço e a modalidade cabem antes da rolagem. O preço ocupou de 746 a 781 px de altura. O contraste medido nos seis textos amostrados da vitrine variou de 5,06:1 a 15,01:1. [Vitrine no celular](../evidencias/redesign-2026-12-01/vitrine-celular.png) · [Vitrine com zoom de 200%](../evidencias/redesign-2026-12-01/vitrine-zoom.png)
- A jornada de compra filtrou a vitrine, abriu e fechou a galeria pelo teclado, conferiu as variações do carrinho e colou CPF, telefone e CEP com máscara. O navegador validou os campos e o checkout recuperou o mesmo pedido após uma interrupção controlada da resposta.
- As contagens do painel corresponderam às filas. O operador abriu o pedido e voltou à origem. Um ajuste de saldo concorrente acionou o aviso junto aos botões do editor. [Painel de pendências](../evidencias/redesign-2026-12-01/pendencias-desktop.png)
- O ambiente de navegador utilizou pagamentos e fretes simulados e arquivos de imagem de teste. A validação das contas externas e da entrega real de mensagens segue o [roteiro de homologação](../homologacao.md).

Os testes e o build usaram dependências do lockfile. Para executar também diretamente na pasta do projeto, foram repostos arquivos de dependências que o OneDrive havia deixado disponíveis somente na nuvem.

## Revisão para o PR

- O checkout passou a salvar CPF e telefone por `PUT /api/me/dados-compra`. Uma regressão HTTP verifica que o nome alterado em outra aba é preservado.
- Ao expirar a sessão aberta no carrinho, a tela recolhe os dados pessoais. O comprador pode entrar novamente e retomar uma tentativa pendente com a mesma chave.
- Ao adicionar novamente uma variação, o carrinho atualiza a foto, o preço e o limite de quantidade. Quando o subtotal da cotação difere da estimativa do carrinho, o resumo apresenta os dois valores antes da confirmação.
- O detalhe do pedido exibe o prazo de transporte em dias corridos, de acordo com o cálculo do backend. O contrato OpenAPI da estimativa pública de frete passou a exigir a quantidade, como a API já exige.

Após essas correções, passaram os 125 testes do backend em PostgreSQL 18, os 102 testes do Angular e os 26 cenários Playwright em desktop e celular emulado. O build de produção concluiu com 409,56 kB no pacote inicial e transferência estimada de 110,35 kB. O JAR inclui a migração V7. A inspeção confirmou que a classe `E2eApplication` ficou restrita aos testes. O OpenAPI foi regenerado e a coleção Insomnia inclui a atualização de dados de compra.
