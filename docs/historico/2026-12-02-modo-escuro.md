# Modo escuro da Loja 3D

Validação local em 02/12/2026 sobre a base `8831c54` e as alterações de tema do frontend. O botão ao lado de Minha conta alternou a aparência durante a navegação, inclusive na gestão. Com o navegador configurado para o modo escuro, a primeira visita à loja abriu em tema claro.

| Verificação | Ambiente e resultado |
| --- | --- |
| `npm test -- --watch=false` e `npm run build` | Node 24.21.0 e Angular 21.2.25. Os 108 testes passaram. O pacote inicial de produção ficou em 412,49 kB, dentro do orçamento. |
| `npm run e2e` | Playwright 1.64.1 com Chromium, desktop e celular emulado. Os 28 cenários passaram com o frontend na porta 4201 e a API de teste na 8082. |
| `./mvnw -o clean package` | Java 21.0.9 e PostgreSQL 18.4 em instância exclusiva na porta 55487, com bases separadas para Maven e E2E. Os 125 testes passaram. A inspeção do JAR confirmou que a fixture de navegador ficou restrita aos testes. |
| Primeira pintura de produção | No Chromium, com o HTML gerado pelo build e os recursos externos bloqueados, o fundo inicial foi branco na primeira visita e com preferência clara. Com preferência escura, o fundo já era grafite (`#14191f`) antes da inicialização do Angular. |

A suíte de navegador abriu a galeria de um produto, o carrinho, o editor administrativo e o diálogo de reembolso. As amostras de texto nesses componentes atingiram pelo menos 4,5:1 nos dois temas. Os testes também cobriram teclado, foco, sincronização entre abas e recarga. A verificação com armazenamento bloqueado usou testes unitários.

Na vitrine e no login, a inspeção dos dois temas cobriu larguras de 1440, 820 e 390 px. Com zoom nativo de 200%, as janelas passaram a medir 720, 410 e 320 px CSS. O conteúdo coube na largura disponível e o botão de tema manteve uma área de pelo menos 44 × 44 px CSS. Nas amostras de ambos os temas, o menor contraste de texto foi 5,78:1, e o menor contraste entre foco, ícones e contornos de campos foi 3,89:1. [Vitrine no desktop](../evidencias/modo-escuro-2026-12-02/vitrine-desktop.png) · [Vitrine no celular](../evidencias/modo-escuro-2026-12-02/vitrine-celular.png)

## Compatibilidade após a revisão

A revisão identificou que o CSS gerado dependia de `light-dark()` para a cor de fundo do menu Minha conta e para o foco por teclado. A correção passou a gerar duas paletas explícitas, inclusive para os componentes do Angular Material. O pacote inicial de produção passou a medir 413,24 kB. No HTML de produção, o Chromium também exibiu o fundo grafite da preferência escura antes de receber a folha de estilos externa e os scripts da aplicação.

No Chromium 111.0.5563.19, `CSS.supports('color', 'light-dark(white, black)')` retornou falso. A página Entrar abriu a partir do build de produção, o botão alternou os dois temas e o menu Minha conta abriu por teclado. O fundo do menu foi branco no tema claro e `#1c232c` no escuro. Nos dois temas, o indicador de foco mediu 3 px de espessura e 3 px de afastamento.
