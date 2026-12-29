import { createServer } from 'node:http';

const port = Number(process.env.E2E_BACKEND_PORT ?? 8180);
const users = {
  'alice@tenant-a.test': { id: '10000000-0000-0000-0000-000000000001', tenant: 'tenant-a' },
  'bob@tenant-b.test': { id: '20000000-0000-0000-0000-000000000002', tenant: 'tenant-b' },
  'carol@tenant-a.test': { id: '10000000-0000-0000-0000-000000000003', tenant: 'tenant-a' },
};

const json = (response, status, body, headers = {}) => {
  response.writeHead(status, { 'content-type': 'application/json', ...headers });
  response.end(JSON.stringify(body));
};

const tokenFor = (user) => {
  const header = Buffer.from(JSON.stringify({ alg: 'none', typ: 'JWT' })).toString('base64url');
  const payload = Buffer.from(JSON.stringify({ sub: user.id, companySlug: user.tenant, exp: Math.floor(Date.now() / 1000) + 3600 })).toString('base64url');
  return `${header}.${payload}.e2e-signature`;
};

const tenantFromAuthorization = (authorization = '') => {
  const token = authorization.replace(/^Bearer\s+/i, '');
  try {
    return JSON.parse(Buffer.from(token.split('.')[1], 'base64url').toString()).companySlug;
  } catch {
    return null;
  }
};

createServer(async (request, response) => {
  const url = new URL(request.url ?? '/', `http://127.0.0.1:${port}`);
  const correlationId = request.headers['x-correlation-id'] ?? 'mock-correlation';

  if (url.pathname === '/actuator/health') return json(response, 200, { status: 'UP' });

  if (request.method === 'POST' && url.pathname === '/api/v1/auth/authenticate') {
    let body = '';
    for await (const chunk of request) body += chunk;
    const credentials = JSON.parse(body || '{}');
    const user = users[credentials.email];
    if (!user || credentials.password !== 'E2e-password-123!' || credentials.companySlug !== user.tenant) {
      return json(response, 401, { code: 'INVALID_CREDENTIALS' }, { 'x-correlation-id': correlationId });
    }
    return json(response, 200, {
      token: tokenFor(user),
      user: { id: user.id, username: credentials.email.split('@')[0], email: credentials.email, roles: ['USER'], companySlug: user.tenant, theme: 'SYSTEM' },
    }, { 'x-correlation-id': correlationId });
  }

  const tenant = tenantFromAuthorization(request.headers.authorization);
  const avatarMatch = url.pathname.match(/^\/api\/v1\/users\/([^/]+)\/avatar-access$/);
  if (request.method === 'GET' && avatarMatch) {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' });
    const owner = Object.values(users).find(candidate => candidate.id === avatarMatch[1] && candidate.tenant === tenant);
    if (!owner) return json(response, 404, { code: 'RESOURCE_NOT_FOUND' });
    return json(response, 200, { userId: owner.id, companyId: tenant === 'tenant-a'
      ? 'aaaaaaaa-0000-0000-0000-000000000001' : 'bbbbbbbb-0000-0000-0000-000000000002' });
  }
  if (request.method === 'GET' && url.pathname === '/api/v1/users/me') {
    let subject;
    try { subject = JSON.parse(Buffer.from(request.headers.authorization.split('.')[1], 'base64url').toString()).sub; }
    catch { return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }); }
    const user = Object.values(users).find(candidate => candidate.id === subject && candidate.tenant === tenant);
    if (!user) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' });
    return json(response, 200, { id: user.id, active: true, companyId: tenant === 'tenant-a'
      ? 'aaaaaaaa-0000-0000-0000-000000000001' : 'bbbbbbbb-0000-0000-0000-000000000002' });
  }
  const companyMatch = url.pathname.match(/^\/api\/v1\/companies\/([^/]+)$/);
  if (request.method === 'GET' && companyMatch) {
    const requestedTenant = companyMatch[1];
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    if (requestedTenant !== tenant) return json(response, 403, { code: 'ACCESS_DENIED', message: 'Acesso negado.' }, { 'x-correlation-id': correlationId });
    return json(response, 200, { id: tenant, name: tenant }, { 'x-correlation-id': correlationId });
  }

  if (request.method === 'POST' && url.pathname === '/api/v1/check-in') {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    return json(response, 200, { tenant, accepted: true }, { 'x-correlation-id': correlationId });
  }

  if (request.method === 'GET' && url.pathname === '/api/v1/schedules/swap-requests') {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    return json(response, 200, [{ id: `swap-${tenant}`, status: 'PENDING', tenant }], { 'x-correlation-id': correlationId });
  }

  if (request.method === 'GET' && url.pathname === '/api/v1/escala/me') {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    return json(response, 200, [{
      id: `shift-${tenant}`, shiftDate: url.searchParams.get('inicio'), startTime: '08:00:00', endTime: '17:00:00',
      workMode: 'PRESENCIAL', status: 'SCHEDULED', employee: { id: `employee-${tenant}`, fullName: `Pessoa ${tenant}` },
    }], { 'x-correlation-id': correlationId });
  }

  if (request.method === 'GET' && url.pathname === '/api/v1/escala/me/atividades') {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    return json(response, 200, [{
      date: url.searchParams.get('inicio'), legendCode: 'TR', legendLabel: `Treinamento ${tenant}`, workMode: 'PRESENCIAL',
    }], { 'x-correlation-id': correlationId });
  }

  const cycleAction = url.pathname.match(/^\/api\/v1\/scheduling\/cycles\/([^/]+)\/(publication-preview|publish|undo-publication)$/);
  if (cycleAction) {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    if (cycleAction[1] !== `cycle-${tenant}`) return json(response, 404, { code: 'RESOURCE_NOT_FOUND' }, { 'x-correlation-id': correlationId });
    if (request.method === 'GET' && cycleAction[2] === 'publication-preview') {
      return json(response, 200, { reference: `preview-${tenant}`, createdShifts: 3 }, { 'x-correlation-id': correlationId });
    }
    if (request.method === 'POST' && cycleAction[2] === 'publish') {
      let body = '';
      for await (const chunk of request) body += chunk;
      if (JSON.parse(body || '{}').previewReference !== `preview-${tenant}`) {
        return json(response, 409, { code: 'PUBLICATION_PREVIEW_STALE', message: 'A escala mudou depois da previa.' }, { 'x-correlation-id': correlationId });
      }
      return json(response, 200, { id: cycleAction[1], status: 'PUBLICADO' }, { 'x-correlation-id': correlationId });
    }
    if (request.method === 'POST' && cycleAction[2] === 'undo-publication') {
      return json(response, 200, { undoneVersion: 1, cycle: { id: cycleAction[1], status: 'RASCUNHO' } }, { 'x-correlation-id': correlationId });
    }
  }

  if (request.method === 'GET' && url.pathname === '/api/v1/scheduling/cycles') {
    if (!tenant) return json(response, 401, { code: 'AUTHENTICATION_REQUIRED' }, { 'x-correlation-id': correlationId });
    return json(response, 200, [{ id: `cycle-${tenant}`, year: 2026, month: 7, status: 'RASCUNHO', tenant }], { 'x-correlation-id': correlationId });
  }

  return json(response, 404, { code: 'NOT_FOUND' }, { 'x-correlation-id': correlationId });
}).listen(port, '127.0.0.1');
