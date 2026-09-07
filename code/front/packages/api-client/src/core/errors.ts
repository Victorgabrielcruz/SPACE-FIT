import type { ApiErrorResponse } from '@space-fit/contracts';

export class ApiClientError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly response: ApiErrorResponse | null,
  ) {
    super(message);
    this.name = 'ApiClientError';
  }

  get correlationId(): string | null {
    return this.response?.correlationId ?? null;
  }
}

export class RequestTimeoutError extends Error {
  constructor(readonly timeoutMs: number) {
    super(`Request timed out after ${timeoutMs} ms`);
    this.name = 'RequestTimeoutError';
  }
}

export class RequestAbortedError extends Error {
  constructor() {
    super('Request was aborted');
    this.name = 'RequestAbortedError';
  }
}

export class NetworkError extends Error {
  constructor(readonly originalCause: unknown) {
    super('Network request failed');
    this.name = 'NetworkError';
  }
}

export function isApiErrorResponse(value: unknown): value is ApiErrorResponse {
  if (!value || typeof value !== 'object') return false;
  const candidate = value as Partial<ApiErrorResponse>;
  return (
    typeof candidate.timestamp === 'string' &&
    typeof candidate.status === 'number' &&
    typeof candidate.error === 'string' &&
    typeof candidate.message === 'string' &&
    typeof candidate.path === 'string' &&
    Array.isArray(candidate.fieldErrors)
  );
}
