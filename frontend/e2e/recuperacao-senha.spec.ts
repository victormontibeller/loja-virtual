import { expect, test } from '@playwright/test';

const api = 'http://localhost:8082/api';
const token = 'r'.repeat(43);
const mensagem =
  'Se houver uma conta com esse e-mail, você receberá as instruções para redefinir sua senha.';

// A API isolada continua obrigatória; somente as novas chamadas de recuperação são controladas.
test.beforeEach(async ({ request, page }) => {
  const status = await request.get(api + '/integracoes/status');
  expect(status.ok(), 'Inicie E2eApplication antes da suíte').toBe(true);
  expect((await status.json()).ambienteTeste, 'Recusar execução contra aplicação normal').toBe(
    true,
  );
  await page.route(api + '/auth/recuperacao-senha', async (route) => {
    expect(route.request().method()).toBe('POST');
    expect(route.request().headers()['authorization']).toBeUndefined();
    await route.fulfill({ status: 202, json: { message: mensagem } });
  });
});

test('login oferece recuperação com confirmação neutra', async ({ page }) => {
  await page.goto('/entrar');
  await page.getByRole('link', { name: 'Esqueci minha senha', exact: true }).click();
  await page.getByRole('textbox', { name: 'E-mail', exact: true }).fill('cliente@example.test');
  await page.getByRole('button', { name: 'Enviar instruções', exact: true }).click();
  await expect(page.getByRole('status').filter({ hasText: mensagem })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Enviar instruções', exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(
    true,
  );
});

test('link limpa fragmento, preserva atalho e confirma redefinição sem apagar checkout', async ({
  page,
}) => {
  await page.addInitScript(() => {
    sessionStorage.setItem(
      'loja-sessao',
      JSON.stringify({
        expira: Date.now() + 600_000,
        token: {
          accessToken: 'jwt-ficticio',
          tokenType: 'Bearer',
          expiresIn: 600,
          role: 'USER',
          clienteId: 7,
        },
      }),
    );
    sessionStorage.setItem('loja-checkout:7', 'tentativa-pendente');
    localStorage.setItem('loja-carrinho', '[]');
  });
  await page.route(api + '/auth/redefinicao-senha', async (route) => {
    expect(route.request().headers()['authorization']).toBeUndefined();
    expect(route.request().postDataJSON()).toEqual({
      token,
      password: 'Minha-nova-senha-2026',
    });
    await route.fulfill({ status: 204 });
  });
  await page.goto('/redefinir-senha#token=' + token);
  await expect(page).toHaveURL(/\/redefinir-senha$/);
  const skip = page.getByRole('link', {
    name: 'Pular para o conteúdo',
    exact: true,
  });
  await skip.focus();
  await skip.press('Enter');
  await expect(page).toHaveURL(/\/redefinir-senha#conteudo$/);
  await expect(page.locator('#conteudo')).toBeFocused();
  await page.getByLabel('Nova senha', { exact: true }).fill('Minha-nova-senha-2026');
  await page.getByLabel('Confirmar nova senha', { exact: true }).fill('Minha-nova-senha-2026');
  await page.getByRole('button', { name: 'Redefinir senha', exact: true }).click();
  await expect(page.getByRole('status').filter({ hasText: 'Senha redefinida' })).toBeVisible();
  expect(await page.evaluate(() => sessionStorage.getItem('loja-sessao'))).toBeNull();
  expect(await page.evaluate(() => sessionStorage.getItem('loja-checkout:7'))).toBe(
    'tentativa-pendente',
  );
  expect(await page.evaluate(() => localStorage.getItem('loja-carrinho'))).toBe('[]');
  expect(await page.evaluate(() => JSON.stringify([sessionStorage, localStorage]))).not.toContain(
    token,
  );
  await expect(
    page.getByRole('link', { name: 'Entrar com a nova senha', exact: true }),
  ).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(
    true,
  );
});

test('link expirado orienta solicitar outro e não reaproveita senha', async ({ page }) => {
  await page.route(api + '/auth/redefinicao-senha', (route) =>
    route.fulfill({
      status: 400,
      json: { code: 'RECUPERACAO_INVALIDA', message: 'Link inválido.' },
    }),
  );
  await page.goto('/redefinir-senha#token=' + token);
  await page.getByLabel('Nova senha', { exact: true }).fill('Minha-nova-senha-2026');
  await page.getByLabel('Confirmar nova senha', { exact: true }).fill('Minha-nova-senha-2026');
  await page.getByRole('button', { name: 'Redefinir senha', exact: true }).click();
  await expect(page.getByRole('link', { name: 'Solicitar novo link', exact: true })).toBeVisible();
  await expect(page.getByLabel('Nova senha', { exact: true })).toHaveCount(0);
});

test('recarregar sem fragmento exige reabrir o link', async ({ page }) => {
  await page.goto('/redefinir-senha#token=' + token);
  await expect(page).toHaveURL(/\/redefinir-senha$/);
  await expect(page.getByLabel('Nova senha', { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByRole('link', { name: 'Solicitar novo link', exact: true })).toBeVisible();
});
