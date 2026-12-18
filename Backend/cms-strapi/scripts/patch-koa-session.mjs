// FR-005: remove with the Zod override once Strapi ships a Zod 4 compatible koa-session.
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { dirname, join, normalize } from 'node:path';
import ts from 'typescript';

const require = createRequire(import.meta.url);
const fromCore = createRequire(require.resolve('@strapi/core'));
const manifest = fromCore.resolve('koa-session/package.json');
const root = dirname(manifest);
const source = join(root, 'src/index.ts');
const original = readFileSync(source, 'utf8');
const fromSession = createRequire(manifest);

if (fromCore(manifest).version !== '7.0.2' ||
    fromSession('zod/package.json').version !== '4.6.7' ||
    createHash('sha256').update(original).digest('hex') !==
      'f92936f982516ae44bb5665e93c208f0d98156ff1a86288db00ebfaa9a5ba79a') {
  throw new Error('Unexpected koa-session source or dependency version. Review FR-005 before upgrading.');
}

// Preserve each input and return schema. Leave the original source intact for repeat installs.
const patched = original.replace(/\.args\(([^\n]+)\)\s*\.returns\(/g, '.input([$1]).output(');
if (patched.match(/\.input\(/g)?.length !== 10) {
  throw new Error('Expected ten koa-session callback schemas.');
}

for (const [format, module] of [['commonjs', ts.ModuleKind.CommonJS], ['esm', ts.ModuleKind.ES2022]]) {
  const options = {
    module, target: ts.ScriptTarget.ES2022, moduleResolution: ts.ModuleResolutionKind.Node10,
    esModuleInterop: true, strictNullChecks: true, skipLibCheck: true,
    declaration: true, noEmitOnError: true, outDir: join(root, 'dist', format),
  };
  const host = ts.createCompilerHost(options);
  // TypeScript otherwise infers ESM for both builds from the package's "type": "module".
  const load = host.getSourceFile;
  host.getSourceFile = (file, ...args) => normalize(file) === source
    ? ts.createSourceFile(file, patched, options.target, true)
    : load(file, ...args);
  const program = ts.createProgram([source], options, host);
  // Only the public entry point and its types change. Keep the upstream session implementation.
  const entry = program.getSourceFile(source);
  if (entry?.text !== patched) {
    throw new Error('TypeScript did not load the adapted koa-session entry point.');
  }
  const result = program.emit(entry);
  if (result.emitSkipped) {
    throw new Error(ts.formatDiagnostics(result.diagnostics, host));
  }
}
