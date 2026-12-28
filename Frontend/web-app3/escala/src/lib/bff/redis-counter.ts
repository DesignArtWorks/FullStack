import { Socket, isIP } from 'node:net';
import { connect } from 'node:tls';

type RedisConfig = { host: string; port: number; tls: boolean; username?: string; password?: string };

export function allowMemoryFallback() {
  const mode = process.env.NODE_ENV;
  return process.env.REDIS_ALLOW_MEMORY_FALLBACK === 'true'
    && (mode === 'development' || mode === 'test')
    && (process.env.APP_ENV === undefined || process.env.APP_ENV === mode);
}

export async function incrementRedisBucket(key: string, windowMs: number) {
  const count = await tryIncrement(key, windowMs);
  if (count === null) reportFailure();
  return count;
}

// Process-local cumulative counters. No request, key, URL or exception enters telemetry.
const failures = {
  blocked: { total: 0, nextReport: 0 },
  local_fallback: { total: 0, nextReport: 0 },
};

function reportFailure() {
  const outcome = allowMemoryFallback() ? 'local_fallback' : 'blocked';
  const counter = failures[outcome];
  counter.total++;
  const now = Date.now();
  if (now < counter.nextReport) return;
  counter.nextReport = now + 60_000;
  console.warn(JSON.stringify({
    metric: 'escala.redis.failures', service: 'bff', operation: 'rate_limit',
    outcome, total: counter.total,
  }));
}

async function tryIncrement(key: string, windowMs: number) {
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
  const { REDIS_URL, REDIS_HOST, REDIS_PORT, REDIS_USERNAME, REDIS_PASSWORD, REDIS_TLS } = process.env;
  const url = REDIS_URL ? new URL(REDIS_URL) : undefined;
  if (url && (!['redis:', 'rediss:'].includes(url.protocol) || url.search || url.hash
    || (url.pathname && url.pathname !== '/'))) return null;
  if (REDIS_TLS !== undefined && !['true', 'false'].includes(REDIS_TLS)) return null;
  const tls = url ? url.protocol === 'rediss:' : REDIS_TLS === 'true';
  if (url && REDIS_TLS !== undefined && tls !== (REDIS_TLS === 'true')) return null;

  const host = url ? url.hostname : REDIS_HOST;
  const port = Number((url ? url.port : REDIS_PORT) || 6379);
  const username = url ? decodeURIComponent(url.username) : REDIS_USERNAME;
  const password = url ? decodeURIComponent(url.password) : REDIS_PASSWORD;
  if (!host || !Number.isInteger(port) || port < 1 || port > 65535) return null;
  if (tls) {
    if (!username?.trim() || username === 'default' || !password?.trim()) return null;
  } else {
    const mode = process.env.NODE_ENV;
    if (username || REDIS_USERNAME || (mode !== 'development' && mode !== 'test')
      || (process.env.APP_ENV !== undefined && process.env.APP_ENV !== mode)) return null;
  }
  return { host, port, tls, username, password };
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
    const { host, port, tls, username, password } = config;
    const socket = tls
      ? connect({ host, port, servername: isIP(host) ? undefined : host,
          minVersion: 'TLSv1.2', rejectUnauthorized: true })
      : new Socket();
    const sendCommands = () => socket.write(commands.map(encodeRedisCommand).join(''));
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
          if (line !== '+OK' || buffer.length !== 0) return fail();
          awaitingAuth = false;
          sendCommands();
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
    const ready = () => {
      if (!password) return sendCommands();
      socket.write(encodeRedisCommand(username ? ['AUTH', username, password] : ['AUTH', password]));
    };
    if (tls) socket.once('secureConnect', ready);
    else socket.connect(port, host, ready);
  });
}
