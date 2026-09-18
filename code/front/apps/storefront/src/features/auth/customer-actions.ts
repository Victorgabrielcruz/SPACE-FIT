import { createSpaceFitApiClient } from '@space-fit/api-client';

export const storefrontAuthApi = createSpaceFitApiClient();

const PENDING_ACTION_KEY = 'spacefit.auth.pending-action';
const FAVORITES_KEY = 'spacefit.favorites';

export type PendingCustomerAction =
  | { kind: 'cart'; productVariantId: string; quantity: number; returnTo: string }
  | { kind: 'favorite'; productId: string; favorite: boolean; returnTo: string };

export async function requireCustomer(action: PendingCustomerAction): Promise<boolean> {
  try {
    const cached = storefrontAuthApi.auth.peekSession();
    const session = cached?.authenticated ? cached : await storefrontAuthApi.auth.session();
    if (session.authenticated && session.customerId) return true;
  } catch {
    // The login page will retry the session endpoint and present connection errors.
  }
  savePendingAction(action);
  window.location.assign(loginUrl(action.returnTo));
  return false;
}

export function loginUrl(returnTo: string) {
  return `/login?returnTo=${encodeURIComponent(safeReturnTo(returnTo))}`;
}

export function safeReturnTo(value: string | null | undefined) {
  if (!value?.startsWith('/') || value.startsWith('//') || value.startsWith('/login')) return '/';
  return value;
}

export function currentReturnTo() {
  return safeReturnTo(`${window.location.pathname}${window.location.search}${window.location.hash}`);
}

export function savePendingAction(action: PendingCustomerAction) {
  sessionStorage.setItem(PENDING_ACTION_KEY, JSON.stringify(action));
}

export function takePendingAction(): PendingCustomerAction | null {
  const raw = sessionStorage.getItem(PENDING_ACTION_KEY);
  sessionStorage.removeItem(PENDING_ACTION_KEY);
  if (!raw) return null;
  try {
    const value = JSON.parse(raw) as Partial<PendingCustomerAction>;
    if (value.kind === 'cart' && typeof value.productVariantId === 'string'
      && typeof value.quantity === 'number' && typeof value.returnTo === 'string') {
      return { kind: 'cart', productVariantId: value.productVariantId, quantity: value.quantity,
        returnTo: safeReturnTo(value.returnTo) };
    }
    if (value.kind === 'favorite' && typeof value.productId === 'string'
      && typeof value.favorite === 'boolean' && typeof value.returnTo === 'string') {
      return { kind: 'favorite', productId: value.productId, favorite: value.favorite,
        returnTo: safeReturnTo(value.returnTo) };
    }
  } catch {
    return null;
  }
  return null;
}

export async function continuePendingAction(fallbackReturnTo: string) {
  const pending = takePendingAction();
  if (!pending) return safeReturnTo(fallbackReturnTo);
  try {
    if (pending.kind === 'cart') {
      await storefrontAuthApi.checkout.addCartItem({
        productVariantId: pending.productVariantId,
        quantity: pending.quantity,
      });
    } else {
      await setProductFavorite(pending.productId, pending.favorite);
    }
    return pending.returnTo;
  } catch (error) {
    savePendingAction(pending);
    throw error;
  }
}

export function isProductFavorite(productId: string) {
  return readFavorites().includes(productId);
}

export async function loadProductFavorite(productId: string, signal?: AbortSignal) {
  const session = storefrontAuthApi.auth.peekSession();
  if (session && (!session.authenticated || !session.customerId)) return false;
  try {
    const status = await storefrontAuthApi.favorites.status([productId], signal);
    const favorite = status.favoriteProductIds.includes(productId);
    cacheProductFavorite(productId, favorite);
    return favorite;
  } catch {
    return isProductFavorite(productId);
  }
}

export async function setProductFavorite(productId: string, favorite: boolean) {
  if (favorite) await storefrontAuthApi.favorites.add(productId);
  else await storefrontAuthApi.favorites.remove(productId);
  cacheProductFavorite(productId, favorite);
}

function cacheProductFavorite(productId: string, favorite: boolean) {
  const favorites = new Set(readFavorites());
  if (favorite) favorites.add(productId);
  else favorites.delete(productId);
  localStorage.setItem(FAVORITES_KEY, JSON.stringify([...favorites]));
  window.dispatchEvent(new CustomEvent('spacefit:favorites-changed', { detail: { productId, favorite } }));
}

function readFavorites(): string[] {
  try {
    const value = JSON.parse(localStorage.getItem(FAVORITES_KEY) ?? '[]');
    return Array.isArray(value) ? value.filter((item): item is string => typeof item === 'string') : [];
  } catch {
    return [];
  }
}
