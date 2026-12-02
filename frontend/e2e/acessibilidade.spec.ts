import { expect, test, type Locator } from '@playwright/test';
import { conferirContrasteDaSuperficie } from './contraste';

async function conferirPaletaCompativel(raiz: Locator) {
  // O Chromium atual aceita light-dark(), mas versões atendidas pela loja ignoram essa função.
  for (const token of ['--surface', '--focus', '--mat-sys-surface']) {
    const cor = await raiz.evaluate(
      (html, nome) => getComputedStyle(html).getPropertyValue(nome).trim(),
      token,
    );
    expect(cor, token).not.toBe('');
    expect(cor, token).not.toContain('light-dark(');
  }
}

// Use only the isolated E2eApplication backend; these checks never target production.
test.beforeEach(async ({ request }) => {
  const status = await request.get('http://localhost:8082/api/integracoes/status');
  expect(status.ok(), 'Inicie E2eApplication antes da suíte').toBe(true);
  expect((await status.json()).ambienteTeste, 'Recusar execução contra aplicação normal').toBe(
    true,
  );
});

test('ações utilitárias mantêm nome acessível em desktop, tablet e celular', async ({ page }) => {
  await page.goto('/');
  for (const width of [1440, 1100, 390]) {
    await page.setViewportSize({ width, height: 900 });
    const tema = page.getByRole('button', { name: 'Ativar modo escuro', exact: true });
    await expect(tema).toBeInViewport({ ratio: 1 });
    const area = await tema.boundingBox();
    expect(area!.width).toBeGreaterThanOrEqual(44);
    expect(area!.height).toBeGreaterThanOrEqual(44);
    await expect(page.locator('summary')).toHaveAccessibleName('Minha conta');
    await expect(page.getByRole('link', { name: 'Suporte', exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Carrinho, 0 itens', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Buscar', exact: true })).toBeVisible();
  }
});

test('tema inicia claro, alterna pelo teclado e mantém a escolha entre abas', async ({
  page,
  context,
}) => {
  await page.emulateMedia({ colorScheme: 'dark' });
  await page.goto('/');
  const raiz = page.locator('html');
  const produto = page.getByRole('heading', { name: 'Organizador modular', exact: true });
  await expect(raiz).toHaveAttribute('data-tema', 'claro');
  await expect(raiz).toHaveCSS('color-scheme', 'light');
  await conferirPaletaCompativel(raiz);
  await conferirContrasteDaSuperficie(produto, 'claro');
  await page.getByRole('button', { name: 'Ativar modo escuro', exact: true }).press('Enter');
  const ativarClaro = page.getByRole('button', { name: 'Ativar modo claro', exact: true });
  await expect(ativarClaro).toBeFocused();
  await expect(ativarClaro).toHaveCSS('outline-style', 'solid');
  await expect(raiz).toHaveAttribute('data-tema', 'escuro');
  await expect(raiz).toHaveCSS('color-scheme', 'dark');
  await conferirPaletaCompativel(raiz);
  await conferirContrasteDaSuperficie(produto, 'escuro');

  const aba = await context.newPage();
  // O documento inicial precisa exibir o tema enquanto os estilos externos e o Angular carregam.
  await aba.route('**/*', (rota) =>
    ['script', 'stylesheet'].includes(rota.request().resourceType())
      ? rota.abort()
      : rota.continue(),
  );
  await aba.goto('/entrar');
  await expect(aba.locator('app-root')).toBeEmpty();
  await expect(aba.locator('html')).toHaveAttribute('data-tema', 'escuro');
  await expect(aba.locator('html')).toHaveCSS('color-scheme', 'dark');
  await aba.unrouteAll();
  await aba.reload();
  await aba.getByRole('button', { name: 'Ativar modo claro', exact: true }).press('Space');
  await expect(raiz).toHaveAttribute('data-tema', 'claro');
  await expect(page.getByRole('button', { name: 'Ativar modo escuro', exact: true })).toBeVisible();
  await conferirContrasteDaSuperficie(produto, 'claro');
  expect(await page.evaluate(() => localStorage.getItem('loja-tema'))).toBe('claro');
});

test('Escape fecha Minha conta e devolve foco ao acionador', async ({ page }) => {
  await page.goto('/');
  const account = page.locator('summary');
  await account.focus();
  await account.press('Enter');
  const entrar = page.getByRole('link', { name: 'Entrar', exact: true });
  await expect(entrar).toBeVisible();
  await page.keyboard.press('Tab');
  await expect(entrar).toBeFocused();
  await page.keyboard.press('Escape');
  await expect(entrar).toBeHidden();
  await expect(account).toBeFocused();
});

test('drawer mantém Tab dentro do painel e restaura foco ao selecionar a página atual', async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/');
  await page.getByRole('button', { name: 'Ativar modo escuro', exact: true }).click();
  const trigger = page.getByRole('button', { name: 'Categorias', exact: true });
  await trigger.click();
  const dialog = page.getByRole('dialog', { name: 'Categorias', exact: true });
  const close = dialog.getByRole('button', { name: 'Fechar menu', exact: true });
  await expect(close).toBeFocused();
  await conferirContrasteDaSuperficie(
    dialog.getByRole('heading', { name: 'Categorias', exact: true }),
    'escuro',
  );
  await page.keyboard.press('Shift+Tab');
  await expect(dialog.getByRole('link', { name: 'Como funciona', exact: true })).toBeFocused();
  await page.keyboard.press('Tab');
  await expect(close).toBeFocused();
  await dialog.getByRole('link', { name: 'Todos os produtos', exact: true }).click();
  await expect(dialog).toHaveCount(0);
  await expect(trigger).toBeFocused();
  await expect(trigger).toHaveAttribute('aria-expanded', 'false');
  expect(await page.evaluate(() => document.body.style.overflow)).toBe('');
});

test('atalho de conteúdo preserva a navegação de catálogo com fragmento na URL', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto('/');
  const skip = page.getByRole('link', { name: 'Pular para o conteúdo', exact: true });
  await skip.focus();
  await skip.press('Enter');
  await expect(page).toHaveURL(/\/#conteudo$/);
  await expect(page.locator('#conteudo')).toBeFocused();
  await expect(page.locator('.desktop-sidebar')).toBeVisible();
  await expect(
    page.getByRole('navigation', { name: 'Famílias de produtos', exact: true }),
  ).toBeVisible();
});
