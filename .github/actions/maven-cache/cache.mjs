import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';

// #149 FR-01. No fallback across jobs, POMs or Wrapper configurations.
export function scope(job, read = readFileSync) {
  const paths = ['~/.m2/repository'];
  if (job === 'backend-integration') paths.push('~/.m2/wrapper/dists');
  const hash = createHash('sha256');
  for (const file of ['pom.xml', 'mvnw', '.mvn/wrapper/maven-wrapper.properties']) {
    hash.update(read('Backend/java-app1/demo/' + file));
  }
  const key = ['maven-v1', process.platform, process.arch, 'java25', job, hash.digest('hex')].join('-');
  return { paths, key };
}
