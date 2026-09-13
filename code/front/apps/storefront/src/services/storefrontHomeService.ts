/**
 * storefrontHomeService.ts
 *
 * Camada de servico responsavel por conversar com a API da OUSE FLOW.
 * Encapsula a criacao do cliente HTTP (`@space-fit/api-client`) e expoe
 * funcoes de alto nivel para as paginas consumirem, evitando que os
 * componentes de UI conheçam detalhes de transporte (fetch, abort, etc.).
 */
import { createSpaceFitApiClient, RequestAbortedError } from '@space-fit/api-client';
import type { NewsletterSubscriptionRequest, StorefrontHomeResponse } from '@space-fit/contracts';

const apiClient = createSpaceFitApiClient({ fetchFn: (input, init) => fetch(input, init) });

/** Busca a home já consolidada, incluindo produtos e filtros de novidades. */
export function getStorefrontHome(signal: AbortSignal): Promise<StorefrontHomeResponse> {
  return apiClient.storefront.getHome(signal);
}

export async function getFeaturedProducts(signal: AbortSignal) {
  const page = await apiClient.catalog.listProducts({ featured: true, size: 3 }, signal);
  return page.content;
}

export function subscribeNewsletter(request: NewsletterSubscriptionRequest, signal: AbortSignal) {
  return apiClient.storefront.subscribeNewsletter(request, signal);
}

/** Reexportado para as paginas poderem identificar cancelamentos de requisicao (unmount). */
export { RequestAbortedError };
