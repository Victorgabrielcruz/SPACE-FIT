/**
 * storefrontHomeService.ts
 *
 * Camada de servico responsavel por conversar com a API da SPACE FIT.
 * Encapsula a criacao do cliente HTTP (`@space-fit/api-client`) e expoe
 * funcoes de alto nivel para as paginas consumirem, evitando que os
 * componentes de UI conheçam detalhes de transporte (fetch, abort, etc.).
 */
import { createSpaceFitApiClient, RequestAbortedError } from '@space-fit/api-client';
import type { StorefrontHomeResponse } from '@space-fit/contracts';

const apiClient = createSpaceFitApiClient({ fetchFn: (input, init) => fetch(input, init) });

/** Busca os dados da home da storefront (hero, categorias, lancamentos, musas...). */
export function getStorefrontHome(signal: AbortSignal): Promise<StorefrontHomeResponse> {
  return apiClient.storefront.getHome(signal);
}

/** Reexportado para as paginas poderem identificar cancelamentos de requisicao (unmount). */
export { RequestAbortedError };
