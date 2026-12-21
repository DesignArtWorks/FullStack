import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import test from 'node:test';

const require = createRequire(import.meta.url);

test('FR-005: koa-session resolves the patched CMS Zod, without a private Zod 3', () => {
  const fromSession = createRequire(require.resolve('koa-session'));
  assert.equal(fromSession.resolve('zod'), require.resolve('zod'));
  assert.equal(fromSession('zod/package.json').version, '4.6.7');
});

for (const [format, load] of [
  ['CommonJS', () => require('koa-session')],
  ['ESM', () => import('koa-session')],
]) {
  test(`FR-005: ${format} session defaults and callback validation`, async () => {
    const { SessionOptions, createSession } = await load();
    const options = SessionOptions.parse({});
    assert.equal(options.signed, true);
    assert.equal(options.httpOnly, true);
    assert.equal(options.autoCommit, true);
    assert.deepEqual(options.decode(options.encode({ id: 42 })), { id: 42 });

    const app = { context: {}, use() {} };
    assert.throws(() => createSession({ signed: 'false' }, app), { name: 'ZodError' });
    assert.equal(SessionOptions.safeParse({ encode: 1 }).success, false);
    assert.equal(SessionOptions.safeParse({ store: { get: true } }).success, false);
    const custom = SessionOptions.parse({ genid: () => 'test-id' });
    assert.equal(custom.genid({}), 'test-id');
    const invalid = SessionOptions.parse({ genid: () => 42 });
    assert.throws(() => invalid.genid({}), error => error.issues?.[0]?.code === 'invalid_type');
  });
}
