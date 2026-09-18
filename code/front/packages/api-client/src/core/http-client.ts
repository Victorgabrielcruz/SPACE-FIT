import type { ApiErrorResponse } from '@space-fit/contracts';

import {
  ApiClientError,
  isApiErrorResponse,
  NetworkError,
  RequestAbortedError,
  RequestTimeoutError,
} from './errors';
import type { CsrfTokenProvider, FetchFunction, RequestOptions } from './types';
import { buildUrl } from './url';

const MUTATING_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);
const DEFAULT_TIMEOUT_MS = 10_000;

export interface HttpClientOptions {
  baseUrl?: string;
  timeoutMs?: number;
  fetchFn?: FetchFunction;
}

export class HttpClient {
  readonly baseUrl: string;
  private readonly defaultTimeoutMs: number;
  private readonly fetchFn: FetchFunction;
  private csrfProvider: CsrfTokenProvider | null = null;

  constructor(options: HttpClientOptions = {}) {
    this.baseUrl = options.baseUrl ?? '/api/v1';
    this.defaultTimeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;
    this.fetchFn = options.fetchFn ?? ((input, init) => fetch(input, init));
  }

  setCsrfProvider(provider: CsrfTokenProvider): void {
    this.csrfProvider = provider;
  }

  async request<TResponse, TBody = unknown>(
    path: string,
    options: RequestOptions<TBody> = {},
  ): Promise<TResponse> {
    const method = options.method ?? 'GET';
    const timeoutMs = options.timeoutMs ?? this.defaultTimeoutMs;
    const controller = new AbortController();
    let timedOut = false;
    const abortFromCaller = () => controller.abort(options.signal?.reason);
    options.signal?.addEventListener('abort', abortFromCaller, { once: true });
    if (options.signal?.aborted) abortFromCaller();

    const timer = setTimeout(() => {
      timedOut = true;
      controller.abort();
    }, timeoutMs);

    try {
      const headers = new Headers(options.headers);
      headers.set('Accept', 'application/json');
      if (options.correlationId) headers.set('X-Correlation-ID', options.correlationId);

      if (options.body !== undefined && options.formData !== undefined) {
        throw new Error('Use either body or formData, not both');
      }
      const hasJsonBody = options.body !== undefined;
      const hasFormData = options.formData !== undefined;
      if (hasJsonBody) headers.set('Content-Type', 'application/json');

      if (MUTATING_METHODS.has(method) && options.csrf !== false) {
        if (!this.csrfProvider) throw new Error('CSRF provider is not configured');
        const csrf = await this.csrfProvider.getToken(controller.signal);
        headers.set(csrf.headerName, csrf.token);
      }

      const init: RequestInit = {
        method,
        headers,
        credentials: 'include',
        signal: controller.signal,
      };
      if (hasJsonBody) init.body = JSON.stringify(options.body);
      if (hasFormData) init.body = options.formData!;

      const response = await this.fetchFn(buildUrl(this.baseUrl, path, options.query), init);
      const payload = await parseResponseBody(response);

      if (!response.ok) {
        const errorResponse = isApiErrorResponse(payload) ? payload : null;
        throw new ApiClientError(
          errorResponse?.message ?? response.statusText,
          response.status,
          errorResponse,
        );
      }

      return payload as TResponse;
    } catch (error) {
      if (error instanceof ApiClientError) throw error;
      if (timedOut) throw new RequestTimeoutError(timeoutMs);
      if (controller.signal.aborted) throw new RequestAbortedError();
      if (error instanceof Error && error.message === 'CSRF provider is not configured')
        throw error;
      throw new NetworkError(error);
    } finally {
      clearTimeout(timer);
      options.signal?.removeEventListener('abort', abortFromCaller);
    }
  }
}

export async function parseResponseBody(response: Response): Promise<unknown> {
  if (response.status === 204) return undefined;
  const text = await response.text();
  if (!text.trim()) return undefined;
  return JSON.parse(text) as unknown;
}

export function asApiErrorResponse(error: ApiClientError): ApiErrorResponse | null {
  return error.response;
}
