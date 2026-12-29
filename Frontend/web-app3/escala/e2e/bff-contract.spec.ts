import { expect, test, type Page } from '@playwright/test';

const password = 'E2e-password-123!';

async function login(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.locator('input[name="password"]').fill(password);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/dashboard/);
}

async function bffGet(page: Page, path: string) {
  return page.evaluate(async (target) => {
    const response = await fetch(target);
    return { status: response.status, body: await response.json().catch(() => null) };
  }, path);
}

test.describe('Contrato BFF: escala, trocas e ponto', () => {
  test.describe('sem sessão', () => {
    test('rotas privadas do BFF respondem 401 e não chegam ao backend', async ({ request }) => {
      for (const path of ['/api/bff/schedules/swap-requests', '/api/bff/scheduling/cycles', '/api/bff/escala/me/atividades', '/api/bff/scheduling/cycles/cycle-tenant-a/publication-preview']) {
        const response = await request.get(path);
        expect(response.status(), path).toBe(401);
      }
    });
  });

  test.describe('com sessão válida', () => {
    test('lista trocas e ciclos apenas do tenant da sessão', async ({ page }) => {
      await login(page, 'alice@tenant-a.test');

      const swaps = await bffGet(page, '/api/bff/schedules/swap-requests');
      expect(swaps.status).toBe(200);
      expect(swaps.body).toEqual([{ id: 'swap-tenant-a', status: 'PENDING', tenant: 'tenant-a' }]);

      const cycles = await bffGet(page, '/api/bff/scheduling/cycles');
      expect(cycles.status).toBe(200);
      expect(cycles.body[0].tenant).toBe('tenant-a');
    });

    test('usuários de tenants diferentes nunca recebem dados um do outro', async ({ context }) => {
      // 132-ci-integration-e2e:FR-003: authenticate B explicitly; the UI defaults to tenant A.
      const csrf = await (await context.request.get('/api/auth/csrf')).json();
      await context.request.post('/api/auth/callback/credentials', {
        form: { csrfToken: csrf.csrfToken, email: 'bob@tenant-b.test', password, companySlug: 'tenant-b', json: 'true' },
      });
      const session = await (await context.request.get('/api/auth/session')).json();
      expect(session.user.email).toBe('bob@tenant-b.test');

      const swaps = await context.request.get('/api/bff/schedules/swap-requests');
      expect(swaps.status()).toBe(200);
      expect(await swaps.json()).toEqual([{ id: 'swap-tenant-b', status: 'PENDING', tenant: 'tenant-b' }]);

      const crossTenant = await context.request.get('/api/bff/companies/tenant-a');
      expect(crossTenant.status()).toBe(403);
      expect((await crossTenant.json()).code).toBe('ACCESS_DENIED');
    });

    test('check-in ignora tenant enviado no corpo e usa o da sessão', async ({ page, baseURL }) => {
      await login(page, 'alice@tenant-a.test');

      const result = await page.evaluate(async () => {
        const response = await fetch('/api/bff/check-in', {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({ latitude: -23.55, longitude: -46.63, deviceFingerprint: 'e2e', tenantId: 'tenant-b' }),
        });
        return { status: response.status, body: await response.json() };
      });

      expect(baseURL).toBeTruthy();
      expect(result.status).toBe(200);
      expect(result.body.tenant).toBe('tenant-a');
    });

    test('184: publicação do ciclo repassa a prévia confirmada e preserva o código do conflito', async ({ page, context }) => {
      await login(page, 'alice@tenant-a.test');
      const cycle = '/api/bff/scheduling/cycles/cycle-tenant-a';

      const preview = await bffGet(page, `${cycle}/publication-preview`);
      expect(preview.status).toBe(200);

      const publish = (previewReference: string) => page.evaluate(async ([target, reference]) => {
        const response = await fetch(`${target}/publish`, {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({ previewReference: reference }),
        });
        return { status: response.status, body: await response.json() };
      }, [cycle, previewReference]);

      const stale = await publish('velha');
      expect(stale.status).toBe(409);
      expect(stale.body.code).toBe('PUBLICATION_PREVIEW_STALE');
      expect((await publish(preview.body.reference)).status).toBe(200);

      for (const action of ['publish', 'undo-publication']) {
        const external = await context.request.post(`${cycle}/${action}`, { headers: { Origin: 'https://evil.test' }, data: {} });
        expect(external.status(), action).toBe(403);
      }
      const otherTenant = await bffGet(page, '/api/bff/scheduling/cycles/cycle-tenant-b/publication-preview');
      expect(otherTenant.status).toBe(404);
    });

    test('184: o colaborador vê o treinamento publicado e o período muda com o calendário', async ({ page }) => {
      await login(page, 'alice@tenant-a.test');
      await page.goto('/dashboard/escala?data=2027-04-15&visao=month');

      // O backend simulado devolve o treinamento no primeiro dia pedido: 29/03, na grade de abril.
      await expect(page.getByRole('main').getByText('Treinamento tenant-a')).toBeVisible();
      await expect(page.getByRole('heading', { name: /abril 2027/i })).toBeVisible();
      await page.getByRole('button', { name: 'Proximo periodo' }).click();
      await expect(page).toHaveURL(/data=2027-05-15&visao=month/);
      await expect(page.getByRole('heading', { name: /maio 2027/i })).toBeVisible();
      await expect(page.getByRole('main').getByText('Treinamento tenant-a')).toBeVisible();

      await page.getByRole('button', { name: 'Mensal' }).click();
      await page.getByRole('menuitem', { name: 'Anual' }).click();
      await expect(page).toHaveURL(/data=2027-05-15&visao=year/);
      await page.reload();
      await expect(page.getByRole('heading', { name: '2027', exact: true })).toBeVisible();
      await expect(page.getByRole('main').getByRole('img', { name: 'Treinamento tenant-a' })).toBeVisible();

      // Sem data na URL, a tela abre o mesmo dia que o servidor carregou.
      await page.clock.setFixedTime(new Date('2030-01-15T12:00:00Z'));
      await page.goto('/dashboard/escala');
      await expect(page.getByRole('main').getByText('Treinamento tenant-a')).toBeVisible();

      await page.goto('/dashboard/escala?data=2027-05-15&visao=week');
      await expect(page.getByRole('button', { name: 'Semanal' })).toBeVisible();
      await expect(page.getByRole('main').getByText('Treinamento tenant-a')).toBeVisible();
    });

    test('mutações em trocas rejeitam Origin externa', async ({ page, context }) => {
      await login(page, 'alice@tenant-a.test');

      const response = await context.request.post('/api/bff/schedules/swap-requests', {
        headers: { Origin: 'https://evil.test' },
        data: { originalShiftId: 'x' },
      });

      expect(response.status()).toBe(403);
    });
  });
});
