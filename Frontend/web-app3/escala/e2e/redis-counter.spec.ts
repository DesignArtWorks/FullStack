import { expect, test } from '@playwright/test';
import { createServer } from 'node:net';
import { once } from 'node:events';
import { allowMemoryFallback, incrementRedisBucket } from '../src/lib/bff/redis-counter';

test('memory fallback requires opt-in and an unambiguous local mode', () => {
  const original = process.env;
  try {
    for (const mode of ['development', 'test', 'production', 'homolog', 'unknown', undefined]) {
      process.env = { ...original, NODE_ENV: mode, APP_ENV: undefined, REDIS_ALLOW_MEMORY_FALLBACK: 'false' } as NodeJS.ProcessEnv;
      expect(allowMemoryFallback()).toBe(false);
      process.env.REDIS_ALLOW_MEMORY_FALLBACK = 'true';
      expect(allowMemoryFallback()).toBe(mode === 'development' || mode === 'test');
      process.env.APP_ENV = 'production';
      expect(allowMemoryFallback()).toBe(false);
    }
  } finally {
    process.env = original;
  }
});

test('reports bounded Redis failures without request or connection details', async () => {
  const original = process.env;
  const warn = console.warn;
  const messages: string[] = [];
  try {
    process.env = { ...original, NODE_ENV: 'production', REDIS_URL: 'invalid' };
    console.warn = message => messages.push(message);
    for (let i = 0; i < 3; i++) {
      expect(await incrementRedisBucket('tenant:fixture@example.invalid', 1000)).toBeNull();
    }
    expect(messages).toHaveLength(1);
    expect(JSON.parse(messages[0])).toEqual({
      metric: 'escala.redis.failures', service: 'bff', operation: 'rate_limit',
      outcome: 'blocked', total: 1,
    });
    process.env = { ...original, NODE_ENV: 'test', APP_ENV: 'test',
      REDIS_URL: 'invalid', REDIS_ALLOW_MEMORY_FALLBACK: 'true' };
    expect(await incrementRedisBucket('private', 1000)).toBeNull();
    expect(messages).toHaveLength(2);
    expect(JSON.parse(messages[1])).toMatchObject({ outcome: 'local_fallback', total: 1 });
  } finally {
    process.env = original;
    console.warn = warn;
  }
});

test('counter refuses failed AUTH, timeout, truncated replies and missing expiry, then recovers', async () => {
  const original = process.env;
  process.env = { ...original, NODE_ENV: 'test', APP_ENV: 'test' };
  let reply: string | undefined;
  let writes = 0;
  let connections = 0;
  const server = createServer(socket => {
    socket.on('error', () => socket.destroy());
    connections++;
    socket.once('data', () => {
      if (reply === undefined) return;
      if (!reply.startsWith('+OK')) return socket.end(reply);
      const response = reply.slice(5);
      socket.write('+OK\r\n');
      socket.once('data', () => {
        writes++;
        socket.end(response);
      });
    });
  });
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  try {
    const address = server.address();
    if (!address || typeof address === 'string') throw new Error('Expected loopback');
    process.env.REDIS_URL = 'invalid';
    expect(await incrementRedisBucket('test', 1000)).toBeNull();
    process.env.REDIS_URL = `redis://:synthetic@127.0.0.1:${address.port}`;
    for (reply of ['-WRONGPASS synthetic\r\n', '+OK\r\n:1\r\n:0\r\n', '+OK\r\n', undefined]) {
      expect(await incrementRedisBucket('test', 1000)).toBeNull();
    }
    expect(writes).toBe(2);
    expect(connections).toBe(4);
    reply = '+OK\r\n:2\r\n:1\r\n';
    expect(await incrementRedisBucket('test', 1000)).toBe(2);
  } finally {
    process.env = original;
    server.close();
  }
});

test('managed Redis never sends credentials or writes over plaintext', async () => {
  const original = process.env;
  let connections = 0;
  const server = createServer(socket => {
    connections++;
    socket.destroy();
  });
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  try {
    const address = server.address();
    if (!address || typeof address === 'string') throw new Error('Expected loopback');
    for (const mode of ['homolog', 'production', 'unknown']) {
      process.env = { ...original, APP_ENV: mode, REDIS_HOST: '127.0.0.1',
        REDIS_PORT: String(address.port), REDIS_TLS: 'false', REDIS_URL: '' };
      expect(await incrementRedisBucket('test', 1000)).toBeNull();
      process.env.REDIS_URL = `redis://:synthetic@127.0.0.1:${address.port}`;
      expect(await incrementRedisBucket('test', 1000)).toBeNull();
    }
    expect(connections).toBe(0);
  } finally {
    process.env = original;
    server.close();
  }
});
