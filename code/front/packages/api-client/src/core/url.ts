import type { QueryValue } from './types';

function trimTrailingSlashes(value: string): string {
  return value.replace(/\/+$/, '');
}

function ensureLeadingSlash(value: string): string {
  return value.startsWith('/') ? value : `/${value}`;
}

export function buildUrl(baseUrl: string, path: string, query?: object): string {
  const url = `${trimTrailingSlashes(baseUrl)}${ensureLeadingSlash(path)}`;
  if (!query) return url;

  const search = new URLSearchParams();
  for (const [key, rawValue] of Object.entries(query)) {
    const value = rawValue as QueryValue;
    if (value === undefined || value === null) continue;
    const values = Array.isArray(value) ? value : [value];
    for (const item of values) search.append(key, String(item));
  }

  const serialized = search.toString();
  return serialized ? `${url}?${serialized}` : url;
}
