import { test, expect, Page } from '@playwright/test';
import { conferirContrasteDaSuperficie } from './contraste';
// Requires the isolated E2eApplication backend on :8082; never point at production.
const api = 'http://localhost:8082/api';
test.beforeEach(async ({ request }) => {
  const status = await request.get(api + '/integracoes/status');
  expect(status.ok(), 'Inicie E2eApplication antes da suíte').toBeTruthy();
  expect((await status.json()).ambienteTeste, 'Recusar execução contra aplicação normal').toBe(
    true,
  );
});
async function noOverflow(page: Page) {
  expect(
    await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1),
  ).toBe(true);
}
async function conferirRefluxo(page: Page) {
  const anterior = page.viewportSize()!;
  for (const size of [
    { width: 768, height: 1024 },
    { width: 640, height: 450 },
  ]) {
    await page.setViewportSize(size);
    await noOverflow(page);
  }
  await page.setViewportSize(anterior);
  await noOverflow(page);
}
test('famílias, busca, URL, histórico e vazio', async ({ page, isMobile }, testInfo) => {
  await page.goto('/');
  await expect(page.getByText('AMBIENTE DE TESTES CONTROLADOS', { exact: false })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Organizador modular' })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('vitrine.png'), fullPage: true });
  if (isMobile) await page.getByRole('button', { name: 'Categorias', exact: true }).click();
  await page
    .getByRole('navigation', { name: 'Famílias de produtos' })
    .filter({ visible: true })
    .getByRole('link', { name: 'Casa & organização' })
    .click();
  await expect(page).toHaveURL(/familiaId=/);
  await page.getByRole('searchbox', { name: 'Buscar peças' }).fill('Vaso');
  await page.getByRole('button', { name: 'Buscar', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Vaso geométrico', exact: true })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Organizador modular' })).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole('searchbox')).toHaveValue('Vaso');
  await page.goBack();
  await expect(page.getByRole('heading', { name: 'Organizador modular' })).toBeVisible();
  await page.getByRole('searchbox').fill('nenhuma-peca-assim');
  await page.getByRole('button', { name: 'Buscar', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Nenhuma peça encontrada' })).toBeVisible();
  await noOverflow(page);
});
test('navegação acessível, drawer e restauração de foco', async ({ page, isMobile }) => {
  await page.goto('/');
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Pular para o conteúdo' })).toBeFocused();
  if (isMobile) {
    const trigger = page.getByRole('button', { name: 'Categorias', exact: true });
    await trigger.click();
    const dialog = page.getByRole('dialog', { name: 'Categorias', exact: true });
    await expect(dialog).toBeVisible();
    await expect(page.getByRole('button', { name: 'Fechar menu' })).toBeFocused();
    await page.keyboard.press('Shift+Tab');
    await expect(dialog.locator(':focus')).toHaveCount(1);
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(trigger).toBeFocused();
    await trigger.click();
    await page.getByRole('button', { name: 'Fechar menu' }).click();
    await expect(trigger).toBeFocused();
  }
  await page.getByRole('link', { name: 'Suporte', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Como podemos ajudar?' })).toBeVisible();
  await expect(page).toHaveTitle('Central de ajuda | Loja 3D');
  await noOverflow(page);
});
test('produto, carrinho, acesso restrito e página inexistente', async ({ page }, testInfo) => {
  await page.goto('/produto/organizador-modular');
  await expect(page).toHaveTitle('Organizador modular | Loja 3D');
  await expect(page.getByText('Imagem não disponível', { exact: true })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('produto.png'), fullPage: true });
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await page.getByRole('link', { name: 'Ver carrinho' }).click();
  await expect(page.getByRole('heading', { name: 'Seu carrinho' })).toBeVisible();
  await expect(page.locator('.desktop-sidebar')).toHaveCount(0);
  await noOverflow(page);
  await page.goto('/admin');
  await expect(
    page.getByRole('heading', { name: 'Este acesso não está disponível' }),
  ).toBeVisible();
  await page.goto('/pagina-inexistente');
  await expect(page.getByRole('heading', { name: 'Não encontramos esta página' })).toBeVisible();
});
test('geometria em tablet, janela baixa e escala equivalente a 200%', async ({ page }) => {
  for (const size of [
    { width: 768, height: 1024 },
    { width: 1280, height: 600 },
    { width: 640, height: 450 },
    { width: 390, height: 844 },
  ]) {
    await page.setViewportSize(size);
    await page.goto('/');
    await expect(page.getByRole('heading', { name: 'Organizador modular' })).toBeVisible();
    await noOverflow(page);
    if (size.width < 1024)
      await expect(page.getByRole('button', { name: 'Categorias', exact: true })).toBeVisible();
    if (size.width === 390) {
      const primeiro = page.locator('app-product-card').first();
      for (const item of [primeiro.getByRole('heading'), primeiro.locator('.price strong')]) {
        await expect(item).toBeInViewport({ ratio: 1 });
      }
    }
    await page.goto('/produto/organizador-modular');
    await expect(
      page.getByRole('heading', { name: 'Organizador modular', exact: true }),
    ).toBeVisible();
    await noOverflow(page);
  }
});

test('conta, endereço e checkout controlado de pedido misto', async ({
  page,
  request,
  isMobile,
}, testInfo) => {
  test.setTimeout(90_000);
  expect(process.env['E2E_ADMIN_EMAIL'], 'Configure o administrador fictício').toBeTruthy();
  expect(process.env['E2E_ADMIN_PASSWORD']).toBeTruthy();
  const adminLogin = await request.post(api + '/auth/login', {
    data: { email: process.env['E2E_ADMIN_EMAIL'], password: process.env['E2E_ADMIN_PASSWORD'] },
  });
  expect(adminLogin.ok()).toBe(true);
  const adminHeaders = { Authorization: 'Bearer ' + (await adminLogin.json()).accessToken };
  const slug = 'e2e-compra-' + Date.now() + '-' + testInfo.project.name;
  const familia = (await (await request.get(api + '/familias')).json())[0];
  const galeria: string[] = [];
  // Duas amostras PNG técnicas no backend isolado exercitam a navegação entre arquivos.
  for (const nome of ['amostra-a.png', 'amostra-b.png']) {
    const upload = await request.post(api + '/admin/imagens', {
      headers: adminHeaders,
      multipart: {
        arquivo: {
          name: nome,
          mimeType: 'image/png',
          buffer: Buffer.from(
            'iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAIAAAD91JpzAAAAEElEQVR4nGMQc10FRAwQCgAaSgQV8rSigQAAAABJRU5ErkJggg==',
            'base64',
          ),
        },
      },
    });
    expect(upload.ok()).toBe(true);
    galeria.push((await upload.json()).url);
  }
  const imagemAzul = galeria[0];
  const produtoInput = {
    codigo: slug,
    slug,
    nome: 'ZZ Fixture ' + slug,
    descricao: 'Produto exclusivo de teste automatizado.',
    cuidados: 'Fixture',
    acabamento: 'Fixture',
    familiaId: familia.id,
    ativo: true,
    imagens: [],
    skus: ['PRONTA_ENTREGA', 'ENCOMENDA'].map((modalidade, i) => ({
      codigo: slug + '-' + i,
      material: 'PLA',
      cor: i ? 'Azul' : 'Grafite',
      tamanho: '12 × 12 × 10 cm',
      imagens: i ? galeria : [],
      comprimentoPecaCm: 12,
      larguraPecaCm: 12,
      alturaPecaCm: 10,
      preco: 49.9,
      modalidade,
      ativo: true,
      estoque: i ? 0 : 4,
      limitePendentes: 5,
      limitePorPedido: 3,
      prazoProducao: i ? 5 : 0,
      pesoGramas: 250,
      comprimentoCm: 18,
      larguraCm: 18,
      alturaCm: 15,
    })),
  };
  const criado = await request.post(api + '/admin/produtos', {
    headers: adminHeaders,
    data: produtoInput,
  });
  expect(criado.ok()).toBe(true);
  const produtoCriado = await criado.json();
  const email = `design-${Date.now()}-${testInfo.project.name}@example.test`,
    password = 'Fixture-only-password-2026';
  const compartilhado = api + '/produtos/' + slug + '/compartilhar?sku=' + produtoCriado.skus[1].id;
  const previa = await request.get(compartilhado);
  expect(previa.ok()).toBe(true);
  expect(await previa.text()).toContain('property="og:image"');
  await page.goto('/?busca=' + encodeURIComponent(slug));
  const tema = isMobile ? 'escuro' : 'claro';
  if (isMobile) await page.getByRole('button', { name: 'Ativar modo escuro', exact: true }).click();
  await page.getByRole('combobox', { name: 'Modalidade' }).selectOption('ENCOMENDA');
  await page.getByRole('checkbox', { name: 'Somente disponíveis' }).check();
  await page.getByRole('combobox', { name: 'Ordenar por' }).selectOption('nome,desc');
  await expect(page).toHaveURL(
    (url) =>
      url.searchParams.get('disponivel') === 'true' && url.searchParams.get('sort') === 'nome,desc',
  );
  await page.reload();
  await expect(page.getByRole('combobox', { name: 'Modalidade' })).toHaveValue('ENCOMENDA');
  await expect(page.getByRole('checkbox', { name: 'Somente disponíveis' })).toBeChecked();
  await expect(page.getByRole('combobox', { name: 'Ordenar por' })).toHaveValue('nome,desc');
  const cartao = page
    .getByRole('link')
    .filter({ has: page.getByRole('heading', { name: produtoInput.nome }) });
  await expect(cartao).toHaveAttribute('href', new RegExp('sku=' + produtoCriado.skus[1].id + '$'));
  await expect(cartao.locator('img')).toHaveAttribute(
    'src',
    new URL(imagemAzul + '?tamanho=miniatura', api).href,
  );
  await page.goto(compartilhado);
  await expect(page.getByRole('heading', { name: produtoInput.nome, exact: true })).toBeVisible();
  await expect(page.getByText('Fotos da opção selecionada')).toBeVisible();
  await expect(page.locator('.gallery .product-image img')).toHaveAttribute(
    'src',
    new URL(imagemAzul, api).href,
  );
  await expect(page.locator('.medidas dd')).toHaveText('12 × 12 × 10 cm');
  await expect(page.getByRole('radio', { name: /Azul/ })).toBeChecked();
  const ampliar = page.getByRole('button', { name: 'Ampliar foto' });
  await ampliar.focus();
  await ampliar.press('Enter');
  const ampliada = page.getByRole('dialog', { name: produtoInput.nome });
  await expect(ampliada.getByRole('button', { name: 'Fechar galeria' })).toBeFocused();
  await conferirContrasteDaSuperficie(
    ampliada.getByRole('heading', { name: produtoInput.nome }),
    tema,
  );
  await page.keyboard.press('ArrowRight');
  await expect(ampliada.getByRole('img')).toHaveAttribute('src', new URL(galeria[1], api).href);
  await expect(ampliada).toContainText('Foto 2 de 2');
  await page.screenshot({ path: testInfo.outputPath('galeria.png') });
  await page.keyboard.press('Escape');
  await expect(ampliada).toHaveCount(0);
  await expect(ampliar).toBeFocused();
  await page.getByRole('textbox', { name: 'CEP para estimar a entrega' }).fill('01001-000');
  await page.getByRole('button', { name: 'Estimar frete' }).click();
  await expect(page.getByRole('list', { name: 'Estimativas de entrega' })).toContainText(
    '5 dias úteis',
  );
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await page.getByRole('radio', { name: /Grafite/ }).check();
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await page.getByRole('link', { name: 'Ver carrinho' }).click();
  await conferirContrasteDaSuperficie(
    page.getByRole('heading', { name: 'Resumo do pedido' }),
    tema,
  );
  const linhaAzul = page.locator('article.cart-line').filter({ hasText: 'Sob encomenda' });
  await expect(linhaAzul.getByRole('link')).toHaveAttribute(
    'href',
    new RegExp('sku=' + produtoCriado.skus[1].id + '$'),
  );
  await expect(linhaAzul.locator('img')).toHaveAttribute(
    'src',
    new URL(imagemAzul + '?tamanho=miniatura', api).href,
  );
  await page.getByRole('link', { name: 'Criar conta', exact: true }).click();
  await page.getByRole('textbox', { name: 'Nome', exact: true }).fill('Comprador de teste');
  await page.getByRole('textbox', { name: 'Email', exact: true }).fill(email);
  await page.getByLabel('Senha', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Criar conta', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Seu carrinho', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Conferir os dados do comprador' }).click();
  await expect(page.getByRole('heading', { name: /Endereço de entrega/ })).toBeFocused();
  const digits = Array.from({ length: 9 }, () => Math.floor(Math.random() * 10));
  for (let len = 9; len < 11; len++) {
    const remainder = digits.reduce((sum, d, i) => sum + d * (len + 1 - i), 0) % 11;
    digits.push(remainder < 2 ? 0 : 11 - remainder);
  }
  const cpf = page.getByRole('textbox', { name: 'CPF', exact: true });
  await cpf.fill('123');
  await expect(cpf).toHaveAttribute('aria-invalid', 'true');
  await expect(cpf).toHaveAccessibleDescription(/11 dígitos/);
  await cpf.fill(digits.join('').replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, '$1.$2.$3-$4'));
  const telefone = page.getByRole('textbox', { name: 'Telefone', exact: true });
  await telefone.fill('(11) 99999-9999');
  expect(await cpf.evaluate((el: HTMLInputElement) => el.checkValidity())).toBe(true);
  expect(await telefone.evaluate((el: HTMLInputElement) => el.checkValidity())).toBe(true);
  const gravacao = page.waitForRequest(
    (r) => r.method() === 'PUT' && r.url() === api + '/me/dados-compra',
  );
  await page.getByRole('button', { name: 'Salvar dados', exact: true }).click();
  expect((await gravacao).postDataJSON()).toEqual({
    cpf: digits.join(''),
    telefone: '11999999999',
  });
  await expect(page.getByText('Dados atualizados.', { exact: true })).toBeVisible();
  for (const [label, value] of Object.entries({
    CEP: '01001-000',
    Logradouro: 'Rua de Teste',
    Número: '123',
    Bairro: 'Centro',
    Cidade: 'São Paulo',
    'Estado (UF)': 'SP',
  }))
    await page.getByRole('textbox', { name: label, exact: true }).fill(value);
  const cepEntrega = page.getByRole('textbox', { name: 'CEP', exact: true });
  expect(await cepEntrega.evaluate((el: HTMLInputElement) => el.checkValidity())).toBe(true);
  await page.getByRole('button', { name: 'Salvar endereço', exact: true }).click();
  const selecionado = page.getByRole('combobox', { name: 'Enviar para' }).locator('option:checked');
  await expect(selecionado).toContainText('Rua de Teste, 123');
  await expect(page).toHaveURL(/\/carrinho$/);
  await page.getByRole('button', { name: 'Calcular frete', exact: true }).click();
  await expect(
    page.getByText('5 dias úteis de preparação + 3 dias de transporte.', { exact: true }),
  ).toBeVisible();
  await conferirRefluxo(page);
  await page.evaluate(() => window.scrollTo(0, 0));
  await page.screenshot({ path: testInfo.outputPath('checkout.png'), fullPage: true });
  // A API creates the order but the browser loses the response; reload must reuse it.
  let primeiraChave = '';
  let primeiroCorpo: unknown;
  let primeiroPedidoId = 0;
  await page.route(
    '**/api/checkouts',
    async (route) => {
      primeiraChave = route.request().headers()['idempotency-key'];
      primeiroCorpo = route.request().postDataJSON();
      const resposta = await route.fetch();
      expect(resposta.ok()).toBe(true);
      primeiroPedidoId = (await resposta.json()).id;
      await route.abort('failed');
    },
    { times: 1 },
  );
  await page.getByRole('button', { name: 'Continuar no Mercado Pago', exact: true }).click();
  await expect(
    page.getByText('Não foi possível conectar à loja. Tente novamente.', { exact: true }),
  ).toBeVisible();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Retome sua tentativa de compra' })).toBeVisible();
  const checkout = page.waitForResponse(
    (r) => r.url().endsWith('/api/checkouts') && r.request().method() === 'POST',
  );
  await page.getByRole('button', { name: 'Recuperar tentativa de pagamento', exact: true }).click();
  const recuperada = await checkout;
  expect(recuperada.ok()).toBeTruthy();
  expect(recuperada.request().headers()['idempotency-key']).toBe(primeiraChave);
  expect(recuperada.request().postDataJSON()).toEqual(primeiroCorpo);
  await expect(page.getByRole('heading', { name: 'Detalhes do pedido' })).toBeVisible();
  expect(new URL(page.url()).pathname).toBe('/conta/pedidos/' + primeiroPedidoId);
  const token = (
    await (await request.post(api + '/auth/login', { data: { email, password } })).json()
  ).accessToken;
  const pedido = await (
    await request.get(api + '/me/pedidos/' + new URL(page.url()).pathname.split('/').pop(), {
      headers: { Authorization: 'Bearer ' + token },
    })
  ).json();
  expect(pedido.id).toBe(primeiroPedidoId);
  expect(pedido.itens).toHaveLength(2);
  expect(Number(pedido.total)).toBe(119.8);
  await expect
    .poll(async () => {
      const r = await request.get(api + '/me/pedidos/' + pedido.id, {
        headers: { Authorization: 'Bearer ' + token },
      });
      return (await r.json()).pagamento;
    })
    .toBe('APROVADO');
  await page.getByRole('button', { name: 'Atualizar', exact: true }).click();
  await expect(page.locator('[data-state="APROVADO"]')).toHaveText('Aprovado');
  await page.screenshot({ path: testInfo.outputPath('pedido.png'), fullPage: true });
  await expect(page.locator('[aria-label="Situação do pedido"]')).toContainText('Pagamento');
  await noOverflow(page);
  await page.goto('/conta');
  const ultimoPedido = page.getByRole('region', { name: 'Último pedido' });
  await expect(ultimoPedido).toContainText(pedido.codigo);
  await expect(ultimoPedido.getByRole('link', { name: 'Acompanhar pedido' })).toHaveAttribute(
    'href',
    '/conta/pedidos/' + pedido.id,
  );
  await expect(page.getByRole('textbox', { name: 'CPF', exact: true })).toHaveValue(
    digits.join(''),
  );
  await expect(page.getByRole('textbox', { name: 'Telefone', exact: true })).toHaveValue(
    '11999999999',
  );
  await conferirRefluxo(page);
  await page.screenshot({ path: testInfo.outputPath('conta.png'), fullPage: true });
  await page.goto('/admin');
  await expect(
    page.getByRole('heading', { name: 'Este acesso não está disponível' }),
  ).toBeVisible();
  expect(
    process.env['E2E_ADMIN_EMAIL'],
    'Configure o administrador da fixture para validar atendimento',
  ).toBeTruthy();
  expect(process.env['E2E_ADMIN_PASSWORD']).toBeTruthy();
  await page.evaluate(() => sessionStorage.clear());
  await page.goto('/entrar');
  await page
    .getByRole('textbox', { name: 'Email', exact: true })
    .fill(process.env['E2E_ADMIN_EMAIL']!);
  await page.getByLabel('Senha', { exact: true }).fill(process.env['E2E_ADMIN_PASSWORD']!);
  await page.getByRole('button', { name: 'Entrar', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Pendências', exact: true })).toBeVisible();
  const filas = page.getByRole('navigation', { name: 'Filas de atendimento' });
  await expect(filas.getByRole('link')).toHaveCount(3);
  const resumo = await (
    await request.get(api + '/admin/pedidos/resumo', { headers: adminHeaders })
  ).json();
  for (const [nome, total] of [
    ['Produção', resumo.producao],
    ['Prontos para envio', resumo.expedicao],
    ['Precisam de análise', resumo.analise],
  ] as const) {
    await expect(
      filas
        .getByRole('link')
        .filter({ has: page.getByRole('heading', { name: nome, exact: true }) })
        .locator('strong'),
    ).toHaveText(String(total));
  }
  await conferirRefluxo(page);
  await page.screenshot({ path: testInfo.outputPath('pendencias.png'), fullPage: true });
  await filas.getByRole('link', { name: /Produção/ }).click();
  await expect(page.getByRole('heading', { name: 'Fila de produção' })).toBeVisible();
  const pedidoDaFila = page.getByRole('article', { name: 'Pedido ' + pedido.codigo });
  await pedidoDaFila.getByRole('link', { name: /Ver detalhes/ }).click();
  await expect(page).toHaveURL(
    (url) =>
      url.pathname === '/admin/pedidos/' + pedido.id &&
      url.searchParams.get('origem') === 'producao',
  );
  await page.getByRole('link', { name: /Voltar à fila de produção/ }).click();
  await expect(page).toHaveURL(/\/admin\/producao$/);
  await expect(pedidoDaFila).toBeVisible();
  await page.goto('/admin');
  await page
    .getByRole('navigation', { name: 'Gestão', exact: true })
    .getByRole('link', { name: 'Catálogo e estoque' })
    .click();
  await expect(page).toHaveURL(/\/admin\/catalogo$/);
  await expect(
    page.getByRole('heading', { name: 'Catálogo & estoque', exact: true }),
  ).toBeVisible();
  await page
    .locator('main')
    .getByRole('searchbox', { name: 'Buscar no catálogo', exact: true })
    .fill(produtoInput.nome);
  await page.locator('main').getByRole('button', { name: 'Buscar', exact: true }).click();
  await page
    .getByRole('article')
    .filter({ has: page.getByRole('heading', { name: produtoInput.nome, exact: true }) })
    .getByRole('button', { name: 'Editar produto', exact: true })
    .click();
  const editor = page.getByRole('dialog', { name: 'Editar produto' });
  await conferirContrasteDaSuperficie(
    editor.getByRole('heading', { name: 'Editar produto' }),
    tema,
  );
  await conferirContrasteDaSuperficie(
    editor.getByRole('textbox', { name: 'Acabamento', exact: true }),
    tema,
  );
  await editor
    .getByRole('textbox', { name: 'Acabamento', exact: true })
    .fill('Acabamento conferido no teste');
  // A concurrent stock update must reject the stale aggregate instead of restoring it.
  const antes = await (
    await request.get(api + '/admin/produtos/' + produtoCriado.id, { headers: adminHeaders })
  ).json();
  const pronto = antes.skus.find(
    (sku: { modalidade: string }) => sku.modalidade === 'PRONTA_ENTREGA',
  );
  const ajuste = await request.put(api + '/admin/skus/' + pronto.id + '/estoque', {
    headers: adminHeaders,
    data: { estoque: pronto.estoque - 1, versao: pronto.versao },
  });
  expect(ajuste.ok()).toBe(true);
  await editor.getByRole('button', { name: 'Salvar produto', exact: true }).click();
  await expect(editor.getByRole('alert')).toContainText('atualize a lista');
  await conferirContrasteDaSuperficie(editor.getByRole('alert'), tema);
  await conferirRefluxo(page);
  await expect(editor.getByRole('alert')).toBeInViewport({ ratio: 1 });
  await expect(editor.getByRole('button', { name: 'Cancelar', exact: true })).toBeInViewport({
    ratio: 1,
  });
  await page.screenshot({ path: testInfo.outputPath('editor.png'), fullPage: true });
  await editor.getByRole('button', { name: 'Cancelar', exact: true }).click();
  await page.locator('main').getByRole('button', { name: 'Buscar', exact: true }).click();
  await page
    .getByRole('article')
    .filter({ has: page.getByRole('heading', { name: produtoInput.nome, exact: true }) })
    .getByRole('button', { name: 'Editar produto', exact: true })
    .click();
  await editor
    .getByRole('textbox', { name: 'Acabamento', exact: true })
    .fill('Acabamento conferido no teste');
  await editor.getByRole('button', { name: 'Salvar produto', exact: true }).click();
  await expect(editor).toHaveCount(0);
  await page
    .getByRole('article')
    .filter({ has: page.getByRole('heading', { name: produtoInput.nome, exact: true }) })
    .getByRole('button', { name: 'Editar produto', exact: true })
    .click();
  await expect(editor.getByRole('textbox', { name: 'Acabamento', exact: true })).toHaveValue(
    'Acabamento conferido no teste',
  );
  await editor.getByRole('button', { name: 'Cancelar', exact: true }).click();
  await page.goto('/admin/pedidos/' + pedido.id);
  await page.getByRole('button', { name: 'Iniciar produção' }).click();
  await expect(page.locator('[data-state="EM_PRODUCAO"]')).toBeVisible();
  await page.getByRole('button', { name: 'Concluir produção' }).click();
  await expect(page.locator('[data-state="CONCLUIDA"]')).toBeVisible();
  await page.goto('/admin');
  await filas.getByRole('link', { name: /Prontos para envio/ }).click();
  await expect(page).toHaveURL(
    (url) => url.pathname === '/admin/pedidos' && url.searchParams.get('fila') === 'EXPEDICAO',
  );
  await pedidoDaFila.getByRole('link', { name: /Ver detalhes/ }).click();
  await page.getByRole('link', { name: /Voltar aos pedidos/ }).click();
  await expect(page.getByRole('heading', { name: 'Prontos para envio' })).toBeVisible();
  await expect(page).toHaveURL((url) => url.searchParams.get('fila') === 'EXPEDICAO');
  await pedidoDaFila.getByRole('link', { name: /Ver detalhes/ }).click();
  await page.getByRole('textbox', { name: 'Código de rastreamento' }).fill('AA123456789BR');
  await page.getByRole('button', { name: 'Registrar envio' }).click();
  await expect(page.locator('[data-state="ENVIADO"]')).toBeVisible();
  await noOverflow(page);
  // Another order, still before shipping, verifies the existing confirmation dialog and refund.
  const headers = { Authorization: 'Bearer ' + token };
  const enderecos = await (await request.get(api + '/me/enderecos', { headers })).json();
  const produto = await (await request.get(api + '/produtos/' + slug)).json();
  const itens = [
    {
      skuId: produto.skus.find((s: { modalidade: string }) => s.modalidade === 'ENCOMENDA').id,
      quantidade: 1,
    },
  ];
  const cotacoes = await (
    await request.post(api + '/fretes/cotacoes', {
      headers,
      data: { enderecoId: enderecos[0].id, itens },
    })
  ).json();
  const novoResponse = await request.post(api + '/checkouts', {
    headers: { ...headers, 'Idempotency-Key': crypto.randomUUID() },
    data: { cotacaoId: cotacoes[0].referencia, enderecoId: enderecos[0].id, itens },
  });
  expect(novoResponse.ok()).toBe(true);
  const novo = await novoResponse.json();
  await expect
    .poll(
      async () =>
        (await (await request.get(api + '/me/pedidos/' + novo.id, { headers })).json()).pagamento,
    )
    .toBe('APROVADO');
  await page.goto('/admin/pedidos/' + novo.id);
  await page.getByRole('button', { name: 'Reembolsar integralmente', exact: true }).click();
  const dialog = page.getByRole('dialog', { name: 'Reembolso integral' });
  await expect(dialog).toBeVisible();
  await conferirContrasteDaSuperficie(
    dialog.getByRole('heading', { name: 'Reembolso integral' }),
    tema,
  );
  await dialog.getByRole('button', { name: 'Voltar' }).click();
  await expect(dialog).toHaveCount(0);
  await page.getByRole('button', { name: 'Reembolsar integralmente', exact: true }).click();
  await dialog.getByRole('button', { name: 'Solicitar reembolso' }).click();
  await expect
    .poll(
      async () =>
        (await (await request.get(api + '/me/pedidos/' + novo.id, { headers })).json()).pagamento,
    )
    .toBe('ESTORNADO');
  await page.getByRole('button', { name: 'Atualizar', exact: true }).click();
  await expect(page.locator('[data-state="ESTORNADO"]')).toHaveText('Reembolsado');
  await page.screenshot({ path: testInfo.outputPath('reembolso.png'), fullPage: true });
  const atual = await (
    await request.get(api + '/admin/produtos/' + produtoCriado.id, { headers: adminHeaders })
  ).json();
  const finalProduto = {
    ...produtoInput,
    versao: atual.versao,
    ativo: false,
    skus: atual.skus.map((sku: Record<string, unknown>) => ({
      ...Object.fromEntries(Object.keys(produtoInput.skus[0]).map((key) => [key, sku[key]])),
      id: sku['id'],
      versao: sku['versao'],
    })),
  };
  expect(
    (
      await request.put(api + '/admin/produtos/' + produtoCriado.id, {
        headers: adminHeaders,
        data: finalProduto,
      })
    ).ok(),
  ).toBe(true);
});
