import { expect, test } from '@playwright/test';

for (const path of ['contact', 'leads', 'auth/google', 'auth/register', 'auth/forgot-password', 'auth/reset-password']) {
  test(`#173 rejects ${path} before proxying without Redis`, async ({ request }) => {
    const response = await request.post(`/api/bff/${path}`, {
      headers: { Origin: 'http://127.0.0.1:3100', 'X-Correlation-ID': 'redis-173' },
      data: { email: 'fixture@example.invalid' },
    });
    expect(response.status()).toBe(503);
    expect(response.headers()['cache-control']).toContain('no-store');
    expect(response.headers()['x-correlation-id']).toBe('redis-173');
    const body = await response.json();
    expect(body).toMatchObject({ status: 503, code: 'SERVICE_UNAVAILABLE', correlationId: 'redis-173' });
    expect(JSON.stringify(body)).not.toContain('fixture@example.invalid');
  });
}
