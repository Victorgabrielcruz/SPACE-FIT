import { AdminClient } from './admin/admin-client';
import { AuthClient } from './auth/auth-client';
import { CatalogClient } from './catalog/catalog-client';
import { CheckoutClient } from './checkout/checkout-client';
import { CsrfTokenManager } from './core/csrf';
import { HttpClient, type HttpClientOptions } from './core/http-client';
import { CustomerClient } from './customer/customer-client';
import { FavoritesClient } from './favorites/favorites-client';
import { StorefrontClient } from './storefront/storefront-client';

export * from './admin/admin-client';
export * from './auth/auth-client';
export * from './catalog/catalog-client';
export * from './checkout/checkout-client';
export * from './core/csrf';
export * from './core/errors';
export * from './core/http-client';
export * from './core/types';
export * from './core/url';
export * from './customer/customer-client';
export * from './favorites/favorites-client';
export * from './storefront/storefront-client';

export interface SpaceFitApiClient {
  http: HttpClient;
  auth: AuthClient;
  catalog: CatalogClient;
  checkout: CheckoutClient;
  customer: CustomerClient;
  favorites: FavoritesClient;
  admin: AdminClient;
  storefront: StorefrontClient;
}

export function createSpaceFitApiClient(options: HttpClientOptions = {}): SpaceFitApiClient {
  const http = new HttpClient(options);
  const csrf = new CsrfTokenManager(http);
  http.setCsrfProvider(csrf);

  return {
    http,
    auth: new AuthClient(http, csrf),
    catalog: new CatalogClient(http),
    checkout: new CheckoutClient(http),
    customer: new CustomerClient(http),
    favorites: new FavoritesClient(http),
    admin: new AdminClient(http),
    storefront: new StorefrontClient(http),
  };
}
