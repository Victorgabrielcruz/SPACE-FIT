import { ApiClientError, RequestAbortedError } from '@space-fit/api-client';
import type { AddressResponse, CartResponse, CustomerProfileResponse } from '@space-fit/contracts';
import { type FormEvent, useEffect, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { AccountHeading, AccountLoginState, AccountNav } from './FavoritesPage';
import { commerceApi, getFavoriteProducts, type FavoriteProduct } from '../services/commerceService';

export function AccountPage() {
  const [profile, setProfile] = useState<CustomerProfileResponse | null>(null);
  const [addresses, setAddresses] = useState<AddressResponse[]>([]);
  const [favorites, setFavorites] = useState<FavoriteProduct[]>([]);
  const [cart, setCart] = useState<CartResponse | null>(null);
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [needsLogin, setNeedsLogin] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      commerceApi.customer.getProfile(controller.signal),
      commerceApi.customer.listAddresses(controller.signal),
      getFavoriteProducts(0, 4, controller.signal),
      commerceApi.checkout.getCart(controller.signal),
    ]).then(([currentProfile, currentAddresses, favoritePage, currentCart]) => {
      setProfile(currentProfile);
      setFullName(currentProfile.fullName);
      setPhone(currentProfile.phone ?? '');
      setAddresses(currentAddresses);
      setFavorites(favoritePage.content);
      setCart(currentCart);
    }).catch((cause) => {
      if (controller.signal.aborted || cause instanceof RequestAbortedError) return;
      if (cause instanceof ApiClientError && cause.status === 401) {
        setNeedsLogin(true);
        return;
      }
      setError('Não foi possível carregar sua conta.');
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false);
    });
    return () => controller.abort();
  }, []);

  async function save(event: FormEvent) {
    event.preventDefault();
    if (saving) return;
    setSaving(true);
    setError('');
    try {
      setProfile(await commerceApi.customer.updateProfile({ fullName: fullName.trim(), phone: phone.trim() || null }));
      setMessage('Perfil atualizado.');
    } catch {
      setError('Não foi possível salvar seus dados.');
    } finally {
      setSaving(false);
    }
  }

  async function logout() {
    try { await commerceApi.auth.logout(); } finally { window.location.assign('/'); }
  }

  const primaryAddress = addresses.find((address) => address.primary) ?? addresses[0];
  return <>
    <a className="sf-skip-link" href="#conta">Pular para o conteúdo</a>
    <StorefrontHeader />
    <main className="sf-account-page sf-container" id="conta" tabIndex={-1}>
      <AccountHeading eyebrow="Seu camarim digital" title={profile ? `Olá, ${profile.fullName.split(' ')[0]}` : 'Minha conta'} text="Cuide dos seus dados e acompanhe as peças separadas para você." />
      <AccountNav active="profile" />
      {error && <p className="sf-account-error" role="alert">{error}</p>}
      <div className="sf-live-region" aria-live="polite">{message}</div>
      {loading ? <p role="status">Carregando seu perfil…</p> : needsLogin ? <AccountLoginState text="Entre para cuidar dos seus dados, favoritos e itens da sacola." returnTo="/minha-conta" /> : profile && <div className="sf-profile-layout">
        <section className="sf-profile-card"><div className="sf-profile-card-heading"><div><span>Dados pessoais</span><h2>Seu perfil</h2></div><Icon>person</Icon></div><form onSubmit={save}><label>Nome completo<input value={fullName} onChange={(event) => setFullName(event.target.value)} minLength={2} maxLength={160} required /></label><label>Telefone<input value={phone} onChange={(event) => setPhone(event.target.value)} type="tel" /></label><button type="submit" disabled={saving}>{saving ? 'Salvando...' : 'Salvar alterações'}</button></form></section>
        <aside className="sf-profile-sidebar"><section><span>Endereço principal</span>{primaryAddress ? <><h2>{primaryAddress.label || 'Entrega'}</h2><p>{primaryAddress.street}, {primaryAddress.number}<br />{primaryAddress.neighborhood}, {primaryAddress.city} - {primaryAddress.state}<br />CEP {primaryAddress.postalCode}</p></> : <><h2>Nenhum endereço</h2><p>Cadastre um endereço durante o checkout para receber seu pedido.</p></>}<small>{addresses.length} {addresses.length === 1 ? 'endereço salvo' : 'endereços salvos'}</small></section><section><span>Sua atividade</span><a href="/favoritos"><strong>{favorites.length}</strong> favoritos recentes <Icon>arrow_forward</Icon></a><a href="/sacola"><strong>{cart?.items.length ?? 0}</strong> itens na sacola <Icon>arrow_forward</Icon></a></section><button type="button" className="sf-profile-logout" onClick={() => void logout()}>Sair da conta</button></aside>
        {favorites.length > 0 && <section className="sf-profile-favorites"><div><span>Sua seleção recente</span><h2>Favoritos no radar</h2><a href="/favoritos">Ver todos</a></div><div>{favorites.map(({ favorite, product }) => <a href={product ? `/produtos/${product.id}` : '/favoritos'} key={favorite.id}>{product?.images[0] ? <img src={product.images[0].url} alt={product.name} /> : <Icon>checkroom</Icon>}<span>{product?.name ?? 'Peça indisponível'}</span></a>)}</div></section>}
      </div>}
    </main>
  </>;
}
