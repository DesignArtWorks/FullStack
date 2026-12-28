import 'server-only';

import { correlationIdFor, errorResponse } from './api-error';
import { incrementRedisBucket, allowMemoryFallback } from './redis-counter';
import { NextResponse } from 'next/server';

type RateLimitOptions = {
  name: string;
  limit: number;
  windowMs: number;
  keyParts?: Array<string | null | undefined>;
};

type RateLimitResult = {
  key: string;
  count: number;
  limit: number;
  windowMs: number;
};

const memoryBuckets = new Map<string, { count: number; expiresAt: number }>();

export async function enforceRateLimit(
  request: Request,
  options: RateLimitOptions
): Promise<NextResponse | null> {
  const result = await incrementRateLimitCounter(request, options);
  if (!result) {
    return errorResponse(503, 'SERVICE_UNAVAILABLE', 'Servico temporariamente indisponivel.', correlationIdFor(request));
  }
  const retryAfterSeconds = Math.max(1, Math.ceil(result.windowMs / 1000));
  const remaining = Math.max(0, result.limit - result.count);

  if (result.count <= result.limit) {
    return null;
  }

  return NextResponse.json(
    {
      message: 'Muitas tentativas para esta operacao. Aguarde e tente novamente.',
      code: 'RATE_LIMITED',
    },
    {
      status: 429,
      headers: {
        'Cache-Control': 'no-store',
        'Retry-After': String(retryAfterSeconds),
        'X-Content-Type-Options': 'nosniff',
        'RateLimit-Limit': String(result.limit),
        'RateLimit-Remaining': String(remaining),
        'RateLimit-Reset': String(Math.floor(Date.now() / 1000) + retryAfterSeconds),
      },
    }
  );
}

async function incrementRateLimitCounter(
  request: Request,
  options: RateLimitOptions
): Promise<RateLimitResult | null> {
  const bucket = Math.floor(Date.now() / options.windowMs);
  const key = [
    'escala',
    'bff',
    'rate-limit',
    options.name,
    String(bucket),
    buildRequestFingerprint(request, options.keyParts),
  ].join(':');

  const distributed = await incrementRedisBucket(key, options.windowMs);
  if (distributed === null && !allowMemoryFallback()) return null;
  const count = distributed ?? incrementMemoryBucket(key, options.windowMs);

  return {
    key,
    count,
    limit: options.limit,
    windowMs: options.windowMs,
  };
}

function buildRequestFingerprint(
  request: Request,
  keyParts: Array<string | null | undefined> = []
) {
  const clientIp =
    request.headers.get('cf-connecting-ip') ||
    request.headers.get('x-real-ip') ||
    request.headers.get('x-forwarded-for')?.split(',')[0]?.trim() ||
    'unknown';

  const userAgent = request.headers.get('user-agent') || 'unknown-agent';
  const extras = keyParts
    .map((value) => value?.trim().toLowerCase())
    .filter((value): value is string => Boolean(value));

  return [clientIp, userAgent, ...extras].join('|');
}

function incrementMemoryBucket(key: string, windowMs: number) {
  const now = Date.now();
  const current = memoryBuckets.get(key);

  if (!current || current.expiresAt <= now) {
    memoryBuckets.set(key, { count: 1, expiresAt: now + windowMs });
    cleanupMemoryBuckets(now);
    return 1;
  }

  current.count += 1;
  return current.count;
}

function cleanupMemoryBuckets(now: number) {
  if (memoryBuckets.size < 500) {
    return;
  }

  for (const [key, entry] of memoryBuckets.entries()) {
    if (entry.expiresAt <= now) {
      memoryBuckets.delete(key);
    }
  }
}
