import { Socket } from 'node:net';

type RedisConfig = { host: string; port: number; password?: string };

export function allowMemoryFallback() {
  const mode = process.env.NODE_ENV;
  return process.env.REDIS_ALLOW_MEMORY_FALLBACK === 'true'
    && (mode === 'development' || mode === 'test')
    && (process.env.APP_ENV === undefined || process.env.APP_ENV === mode);
}

export async function incrementRedisBucket(key: string, windowMs: number) {
  try {
    const config = resolveRedisConfig();
    if (!config) return null;
    const responses = await sendRedisCommands(config, [
      ['INCR', key],
      ['EXPIRE', key, String(Math.max(1, Math.ceil(windowMs / 1000) + 1))],
    ]);
    const count = responses[0];
    return Number.isSafeInteger(count) && count > 0 && responses[1] === 1 ? count : null;
  } catch {
    return null;
  }
}

function resolveRedisConfig(): RedisConfig | null {
  const redisUrl = process.env.REDIS_URL;
  if (redisUrl) {
    const parsed = new URL(redisUrl);
    // TLS and named ACL users require a compatible client. Never silently downgrade.
    if (parsed.protocol !== 'redis:' || parsed.username || !parsed.hostname) return null;
    return {
      host: parsed.hostname,
      port: parsed.port ? Number(parsed.port) : 6379,
      password: decodeURIComponent(parsed.password) || undefined,
    };
  }

  if (!process.env.REDIS_HOST) {
    return null;
  }

  return {
    host: process.env.REDIS_HOST,
    port: process.env.REDIS_PORT ? Number(process.env.REDIS_PORT) : 6379,
    password: process.env.REDIS_PASSWORD || undefined,
  };
}

function buildRedisPayload(password: string | undefined, commands: string[][]) {
  const allCommands = password ? [['AUTH', password], ...commands] : commands;
  return allCommands.map(encodeRedisCommand).join('');
}

function encodeRedisCommand(parts: string[]) {
  const encoded = parts
    .map((part) => `$${Buffer.byteLength(part)}\r\n${part}\r\n`)
    .join('');
  return `*${parts.length}\r\n${encoded}`;
}

// This pipeline accepts only the AUTH acknowledgement and two integer replies.
function sendRedisCommands(config: RedisConfig, commands: string[][]): Promise<number[]> {
  return new Promise((resolve, reject) => {
    const socket = new Socket();
    const replies: number[] = [];
    let awaitingAuth = Boolean(config.password);
    let buffer = '';
    const fail = () => {
      socket.destroy();
      reject(new Error('Redis unavailable'));
    };
    const deadline = setTimeout(fail, 700);
    socket.once('close', () => {
      clearTimeout(deadline);
      if (replies.length !== commands.length) fail();
    });
    socket.once('error', fail);
    socket.on('data', (chunk) => {
      buffer += chunk.toString('utf8');
      if (buffer.length > 1024) return fail();
      while (buffer.includes('\r\n')) {
        const end = buffer.indexOf('\r\n');
        const line = buffer.slice(0, end);
        buffer = buffer.slice(end + 2);
        if (awaitingAuth) {
          if (line !== '+OK') return fail();
          awaitingAuth = false;
          continue;
        }
        if (!/^:[0-9]+$/.test(line)) return fail();
        replies.push(Number(line.slice(1)));
        if (replies.length === commands.length) {
          socket.destroy();
          resolve(replies);
          return;
        }
      }
    });
    socket.connect(config.port, config.host, () => {
      socket.write(buildRedisPayload(config.password, commands));
    });
  });
}
