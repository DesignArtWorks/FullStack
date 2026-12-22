import assert from 'node:assert/strict';
import test from 'node:test';
import { scope } from './cache.mjs';

const read = file => file;
test('only the integration job caches the Wrapper', () => {
  assert.deepEqual(scope('backend-unit', read).paths, ['~/.m2/repository']);
  assert.deepEqual(scope('dependency-scan', read).paths, ['~/.m2/repository']);
  assert.deepEqual(scope('backend-integration', read).paths,
    ['~/.m2/repository', '~/.m2/wrapper/dists']);
});

test('stable key, isolated by job and invalidated by build inputs', () => {
  const { key } = scope('backend-unit', read);
  assert.equal(scope('backend-unit', read).key, key);
  assert.notEqual(scope('dependency-scan', read).key, key);
  for (const name of ['pom.xml', 'mvnw', 'maven-wrapper.properties']) {
    const changed = file => file.endsWith(name) ? 'changed' : file;
    assert.notEqual(scope('backend-unit', changed).key, key);
  }
});
