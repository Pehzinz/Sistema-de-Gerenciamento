import { test, expect } from '@playwright/test';

async function entrar(page) {
  await page.addInitScript(() => {
    sessionStorage.setItem('token', 'admin');
    sessionStorage.setItem('perfil', 'ADMIN');
  });
}

test('local business queries work with AI, payment and messaging disabled', async ({ page }) => {
  await entrar(page);
  await page.route('**/api/integracoes', route => route.fulfill({ json: {
    ia: { provedor: 'none', configurada: false },
    pagamento: { provedor: 'none', configurada: false },
    comunicacao: { provedor: 'none', configurada: false },
  } }));
  await page.route('**/api/agente/consultas/estoque', route => route.fulfill({
    json: { resposta: 'Estoque consultado sem um provedor de IA.' },
  }));
  await page.goto('/agente');
  await expect(page.getByText('Consultas locais · IA opcional', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: '📦 Estoque', exact: true }).click();
  await expect(page.getByText('Estoque consultado sem um provedor de IA.')).toBeVisible();
  await expect(page.getByText('Agente Online', { exact: true })).toHaveCount(0);
});

test('configured provider is reported without claiming a live connection', async ({ page }) => {
  await entrar(page);
  await page.route('**/api/integracoes', route => route.fulfill({
    json: { ia: { provedor: 'gemini', configurada: true } },
  }));
  await page.goto('/agente');
  await expect(page.getByText('IA configurada', { exact: true })).toBeVisible();
});
