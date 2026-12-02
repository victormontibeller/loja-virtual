# Compra e divulgação da Loja 3D

Validação de 01/12/2026 no macOS sobre a base `36c0c5b` e as alterações locais desta entrega. A ficha permite cadastrar e selecionar fotos e medidas por variação. O visitante pode compartilhar a opção e estimar o frete por CEP. O comprador pode completar dados e endereço no carrinho.

| Verificação | Resultado |
| --- | --- |
| Java 21.0.9 e PostgreSQL 18.4, Maven Wrapper com `clean package` | 121 testes aprovados, zero falhas, erros ou ignorados. JAR gerado e inspecionado, com a V7 e sem as classes dos provedores de teste. |
| Migração V6 para V7 | Em um schema isolado com produto e SKU preenchidos na V6, a V7 preservou foto geral, tamanho descritivo, estoque, reserva, versão e medidas embaladas. A galeria da opção começou vazia e as três medidas reais permaneceram nulas. |
| Angular 21.2.25 e Node 24.21.0, `npm test -- --watch=false` e `npm run build` | 76 testes aprovados em 10 arquivos e build de produção concluído. |
| Playwright 1.64.1 com Chrome, `npm run e2e` | 26 cenários aprovados em desktop e celular emulado. |
| Contratos | O OpenAPI versionado corresponde ao documento gerado pela aplicação. A coleção Insomnia contém exemplos da galeria, das medidas e dos dois endpoints públicos. |

O cenário integrado abriu o link de uma encomenda, verificou a foto e as medidas da opção, estimou a entrega antes do cadastro e adicionou também uma peça de pronta entrega. O cliente criou a conta, completou os dados no carrinho, selecionou o endereço recém-salvo e cotou o pedido completo. Após a criação do pedido, o teste interrompeu a resposta ao navegador. A retomada usou a mesma chave e o mesmo comando e recuperou o mesmo pedido.

As suítes usaram cópias locais conferidas com os fontes do repositório, dependências do lockfile e PostgreSQL exclusivo em loopback na porta 55468, com bancos separados para Java e navegador. O frontend E2E usou a porta 4201 e a API de teste, a porta 8082. O guia de [testes](../08_TESTES.md) descreve a reprodução.

O frete e o pagamento do navegador usaram provedores controlados. O HTML de compartilhamento e sua imagem foram verificados localmente. A prévia diretamente no WhatsApp requer acesso por HTTPS público. O aceite das contas externas continua no [roteiro de homologação](../homologacao.md).
