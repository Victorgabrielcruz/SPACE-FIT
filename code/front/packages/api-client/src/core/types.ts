import type { CsrfResponse } from '@space-fit/contracts';

export type QueryPrimitive = string | number | boolean;
export type QueryValue = QueryPrimitive | null | undefined | readonly QueryPrimitive[];
export type QueryParams = Readonly<Record<string, QueryValue>>;
export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

export interface RequestOptions<TBody = unknown> {
  method?: HttpMethod | undefined;
  query?: object | undefined;
  body?: TBody | undefined;
  formData?: FormData | undefined;
  headers?: Readonly<Record<string, string>> | undefined;
  correlationId?: string | undefined;
  signal?: AbortSignal | undefined;
  timeoutMs?: number | undefined;
  csrf?: boolean | undefined;
}

export interface CsrfTokenProvider {
  getToken(signal?: AbortSignal): Promise<CsrfResponse>;
  clear(): void;
}

export type FetchFunction = (input: RequestInfo | URL, init?: RequestInit) => Promise<Response>;
