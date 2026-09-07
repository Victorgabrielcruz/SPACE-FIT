import { api } from '../../app/providers/api';
export const productQueries = {
  list: (query: string, page: number, signal?: AbortSignal) =>
    api.admin.listProducts({ ...(query ? { query } : {}), page, size: 20 }, signal),
  detail: (id: string, signal?: AbortSignal) => api.admin.getProduct(id, signal),
};
