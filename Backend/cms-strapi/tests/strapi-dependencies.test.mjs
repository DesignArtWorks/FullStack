import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import test from 'node:test';

const require = createRequire(import.meta.url);
const fromPlugin = createRequire(require.resolve('html-webpack-plugin'));
const fromPrettyError = createRequire(fromPlugin.resolve('pretty-error'));
const fromRenderKid = createRequire(fromPrettyError.resolve('renderkid'));

test('#169: webpack can still render compilation errors through renderkid', () => {
  const PrettyError = fromPlugin('pretty-error');
  const output = new PrettyError().render(new Error('CMS compilation failed'));
  assert.match(output, /CMS compilation failed/);
});

test('#169: renderkid can select and read nested HTML with its installed parser', () => {
  const { Parser, DomHandler } = fromRenderKid('htmlparser2');
  const selectors = fromRenderKid('css-select');
  const handler = new DomHandler();
  new Parser(handler).end('<div><p>one</p><p><b>two</b></p></div>');
  const match = selectors.compile('div > p:last-child:contains(two)');
  const paragraphs = selectors.selectAll('p', handler.dom);
  assert.deepEqual(paragraphs.map(node => selectors.is(node, match)), [false, true]);
});

for (const consumer of ['@strapi/admin/strapi-admin', '@strapi/cloud-cli']) {
  test(`#169: ${consumer} resolves a working Axios client without network access`, async () => {
    const axios = createRequire(require.resolve(consumer))('axios');
    const client = axios.create({
      baseURL: 'https://cms.invalid',
      adapter: async config => ({ config, status: 200, headers: {}, data: '{"ok":true}' }),
    });
    const result = await client.get('/admin/init');
    assert.equal(client.getUri(result.config), 'https://cms.invalid/admin/init');
    assert.deepEqual(result.data, { ok: true });
  });
}
