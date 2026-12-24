import { NextResponse } from 'next/server';

export type PublicApiError = {
  code: string;
  message: string;
  status: number;
  errorId: string;
  correlationId: string;
};

export const CORRELATION_HEADER = 'X-Correlation-ID';
const SAFE_CORRELATION_ID = /^[A-Za-z0-9][A-Za-z0-9._:-]{0,127}$/;

export function correlationIdFor(request?: Request) {
  const supplied = request?.headers.get(CORRELATION_HEADER);
  return supplied && SAFE_CORRELATION_ID.test(supplied) ? supplied : crypto.randomUUID();
}

export function errorResponse(status: number, code: string, message: string, correlationId: string) {
  const error: PublicApiError = {
    code,
    message,
    status,
    errorId: `ERR-${crypto.randomUUID()}`,
    correlationId,
  };
  return NextResponse.json(error, { status, headers: responseHeaders(correlationId) });
}

export function responseHeaders(correlationId: string) {
  return {
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
    'Referrer-Policy': 'strict-origin-when-cross-origin',
    [CORRELATION_HEADER]: correlationId,
  };
}
