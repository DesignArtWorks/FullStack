import { api } from './axios';

export type RequestOptions = {
  authToken?: string;
  throwOnError?: boolean;
};

function resolveUrl(url: string) {
  if (!url.startsWith('/')) return url;
  if (typeof window !== 'undefined') return url;
  
  const baseUrl = process.env.NEXTAUTH_URL || 'http://localhost:3000';
  return new URL(url, baseUrl).toString();
}

/**
 * Retorna cabeçalhos de autenticacao apenas quando um token
 * for explicitamente fornecido pelo chamador server-side.
 */
async function getAuthHeaders(options?: RequestOptions) {
  const headers: Record<string, string> = {};
  if (options?.authToken) headers.Authorization = `Bearer ${options.authToken}`;
  return headers;
}

function isBffUrl(url: string) {
  return url.startsWith('/api/server/') || url.startsWith('/api/bff/');
}

/**
 * O BFF so autentica pelo cookie do NextAuth (ADR-008) e ignora Authorization.
 * Na renderizacao no servidor o cookie da requisicao original precisa ser repassado;
 * ele so acompanha caminhos relativos do BFF, resolvidos para a propria aplicacao.
 */
async function getServerCookieHeaders(): Promise<Record<string, string>> {
  const { cookies } = await import('next/headers');
  const cookie = (await cookies()).toString();
  return cookie ? { Cookie: cookie } : {};
}

async function getRequestHeaders(url: string, options?: RequestOptions): Promise<Record<string, string>> {
  if (typeof window === 'undefined' && isBffUrl(url) && options?.authToken) {
    return getServerCookieHeaders();
  }
  // Se for uma chamada client-side para /api/server ou /api/bff, o browser envia os cookies automaticamente.
  // Se for uma chamada server-side (ou se um token for explicitamente passado), precisamos do header.
  if (
    (url.startsWith('/api/server') || url.startsWith('/api/bff')) &&
    typeof window !== 'undefined' &&
    !options?.authToken
  ) {
    return {};
  }
  return getAuthHeaders(options);
}

function getHttpErrorMessage(err: unknown, fallback: string) {
  const error = err as {
    message?: string;
    cause?: {
      response?: {
        data?: unknown;
      };
    };
    response?: {
      data?: unknown;
    };
  };
  const data = error.response?.data ?? error.cause?.response?.data;

  if (typeof data === 'string' && data.trim()) return data;
  if (data && typeof data === 'object') {
    const record = data as Record<string, unknown>;
    const message = record.message ?? record.error ?? record.detail;
    if (typeof message === 'string' && message.trim()) return message;
  }

  return error.message || fallback;
}

/** Codigo de erro da API guardado na causa do erro lancado por estas funcoes. */
export function getHttpErrorCode(err: unknown): string | undefined {
  type WithResponse = { response?: { data?: unknown }; cause?: unknown };
  let current = err as WithResponse | undefined;
  for (let depth = 0; current && depth < 3; depth += 1) {
    const data = current.response?.data;
    if (data && typeof data === 'object') {
      const code = (data as Record<string, unknown>).code;
      return typeof code === 'string' ? code : undefined;
    }
    current = current.cause as WithResponse | undefined;
  }
  return undefined;
}

/**
 * Métodos HTTP genéricos.
 */
export async function httpGet<T = any>(
  url: string,
  params?: Record<string, any>,
  options?: RequestOptions
): Promise<T | null> {
  try {
    const headers = await getRequestHeaders(url, options);
    const res = await api.get<T>(resolveUrl(url), { params, headers });
    return res.data;
  } catch (err) {
    const message = getHttpErrorMessage(err, `Erro ao buscar dados de ${url}`);
    if (options?.throwOnError) throw new Error(message, { cause: err });
    console.warn(`[GET] ${url}: ${message}`);
    return null;
  }
}

export async function httpPost<T = any>(url: string, body: any, options?: RequestOptions): Promise<T | null> {
  try {
    const headers = await getRequestHeaders(url, options);
    const res = await api.post<T>(resolveUrl(url), body, { headers });
    return res.data;
  } catch (err) {
    const message = getHttpErrorMessage(err, `Erro ao enviar dados para ${url}`);
    if (options?.throwOnError) throw new Error(message, { cause: err });
    console.warn(`[POST] ${url}: ${message}`);
    return null;
  }
}

export async function httpPut<T = any>(url: string, body: any, options?: RequestOptions): Promise<T | null> {
  try {
    const headers = await getRequestHeaders(url, options);
    const res = await api.put<T>(resolveUrl(url), body, { headers });
    return res.data;
  } catch (err) {
    const message = getHttpErrorMessage(err, `Erro ao atualizar dados em ${url}`);
    if (options?.throwOnError) throw new Error(message, { cause: err });
    console.warn(`[PUT] ${url}: ${message}`);
    return null;
  }
}

export async function httpPatch<T = any>(url: string, body: any, options?: RequestOptions): Promise<T | null> {
  try {
    const headers = await getRequestHeaders(url, options);
    const res = await api.patch<T>(resolveUrl(url), body, { headers });
    return res.data;
  } catch (err) {
    const message = getHttpErrorMessage(err, `Erro ao atualizar dados em ${url}`);
    if (options?.throwOnError) throw new Error(message, { cause: err });
    console.warn(`[PATCH] ${url}: ${message}`);
    return null;
  }
}

export async function httpDelete<T = any>(
  url: string,
  options?: { params?: Record<string, any>; data?: any; authToken?: string; throwOnError?: boolean }
): Promise<T | null> {
  try {
    const headers = await getRequestHeaders(url, options);
    const res = await api.delete<T>(resolveUrl(url), { headers, params: options?.params, data: options?.data });
    return res.data;
  } catch (err) {
    const message = getHttpErrorMessage(err, `Erro ao remover dados em ${url}`);
    if (options?.throwOnError) throw new Error(message, { cause: err });
    console.warn(`[DELETE] ${url}: ${message}`);
    return null;
  }
}
