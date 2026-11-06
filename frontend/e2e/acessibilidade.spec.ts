import { expect, test } from '@playwright/test';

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
    await expect(page.locator('summary')).toHaveAccessibleName('Minha conta');
    await expect(page.getByRole('link', { name: 'Suporte', exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Carrinho, 0 itens', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Buscar', exact: true })).toBeVisible();
  }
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
  const trigger = page.getByRole('button', { name: 'Categorias', exact: true });
  await trigger.click();
  const dialog = page.getByRole('dialog', { name: 'Categorias', exact: true });
  const close = dialog.getByRole('button', { name: 'Fechar menu', exact: true });
  await expect(close).toBeFocused();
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
