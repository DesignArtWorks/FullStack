import { execFileSync } from 'node:child_process';
import { appendFileSync } from 'node:fs';
import { scope } from './cache.mjs';

const mode = process.env.INPUT_MODE;
const { paths, key } = scope(process.env.GITHUB_JOB);
if (!['restore', 'save'].includes(mode)) throw new Error('Invalid Maven cache operation');

try {
  if (mode === 'restore') {
    execFileSync('npm', ['ci', '--ignore-scripts', '--no-audit', '--no-fund', '--fetch-retries=1'], {
      cwd: import.meta.dirname, timeout: 60000, stdio: 'inherit'
    });
    const { restoreCache } = await import('@actions/cache');
    const hit = await restoreCache(paths, key);
    console.log(hit ? 'Maven cache hit' : 'Maven cache miss');
    if (!hit) appendFileSync(process.env.GITHUB_ENV, 'SAVE_MAVEN_CACHE=true\n');
  } else if (process.env.SAVE_MAVEN_CACHE === 'true') {
    const { saveCache } = await import('@actions/cache');
    const id = await saveCache(paths, key);
    if (id < 0) throw new Error('Cache not saved');
    console.log('Saved Maven cache');
  }
} catch {
  console.warn('::warning::Maven cache ' + mode + ' unavailable. Maven checks remain mandatory.');
}
