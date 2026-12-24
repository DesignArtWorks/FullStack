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

test('counter refuses failed AUTH, timeout, truncated replies and missing expiry, then recovers', async () => {
  const original = process.env.REDIS_URL;
  let reply: string | undefined;
  const server = createServer(socket => {
    socket.on('error', () => socket.destroy());
    socket.once('data', () => {
      if (reply !== undefined) socket.end(reply);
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
    reply = '+OK\r\n:2\r\n:1\r\n';
    expect(await incrementRedisBucket('test', 1000)).toBe(2);
  } finally {
    if (original === undefined) delete process.env.REDIS_URL;
    else process.env.REDIS_URL = original;
    server.close();
  }
});
