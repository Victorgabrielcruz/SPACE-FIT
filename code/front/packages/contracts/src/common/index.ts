export type UUID = string;

/** ISO-8601 instant with an offset, normally UTC (`2026-09-06T12:34:56Z`). */
export type InstantString = string;

/** ISO-8601 local date-time without a required offset. */
export type LocalDateTimeString = string;

/** Jackson currently serializes Java BigDecimal values as JSON numbers. */
export type Decimal = number;

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface FieldErrorResponse {
  field: string;
  message: string;
}

export interface ApiErrorResponse {
  timestamp: InstantString;
  status: number;
  error: string;
  message: string;
  path: string;
  correlationId: UUID | null;
  fieldErrors: FieldErrorResponse[];
}
