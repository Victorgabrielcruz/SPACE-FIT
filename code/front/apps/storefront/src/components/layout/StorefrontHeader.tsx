import type { StorefrontFeaturedCategoryResponse } from '@space-fit/contracts';
import { type FormEvent, useRef, useState } from 'react';
import logo from '../../assets/images/ouse-flow-logo.png';
import { Icon } from '../Icon';
import { CommerceHeaderActions } from './CommerceHeaderActions';

type StorefrontHeaderProps = {
  categories?: StorefrontFeaturedCategoryResponse[];
};

export function StorefrontHeader({ categories = [] }: StorefrontHeaderProps) {
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState('');
  const searchButton = useRef<HTMLButtonElement>(null);

  function submitSearch(event: FormEvent) {
    event.preventDefault();
    const normalized = query.trim();
    if (normalized) window.location.assign(`/catalogo?q=${encodeURIComponent(normalized)}`);
  }

  return (
    <>
      <div className="sf-announcement">
        <span className="sf-visually-hidden">Enviamos para todo o Brasil</span>
        <div className="sf-announcement-track" aria-hidden="true">
          {[0, 1].map((group) => (
            <div className="sf-announcement-group" key={group}>
              {Array.from({ length: 4 }, (_, index) => (
                <span key={index}>
                  Enviamos para todo o Brasil <b>✦</b>
                </span>
              ))}
            </div>
          ))}
        </div>
      </div>
      <header className="sf-header">
        <nav className="sf-navigation" aria-label="Navegação principal">
          <div className="sf-nav-links">
            <a href="/catalogo?sort=latest">Novo</a>
            {categories
              .filter((category) => category.parentId === null)
              .map((category) => (
                <a href={category.publicPath} key={category.id}>
                  {category.name}
                </a>
              ))}
          </div>
          <a className="sf-logo" href="/" aria-label="OUSE FLOW — página inicial">
            <img src={logo} alt="OUSE FLOW" className="sf-logo-img" height={64} />
          </a>
          <div className="sf-header-actions">
            <form className="sf-header-search" onSubmit={submitSearch}>
              <label className="sf-visually-hidden" htmlFor="desktop-storefront-search">
                Buscar na boutique
              </label>
              <button type="submit" aria-label="Pesquisar na boutique">
                <Icon>search</Icon>
              </button>
              <input
                id="desktop-storefront-search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Buscar na boutique..."
              />
            </form>
            <button
              type="button"
              ref={searchButton}
              className="sf-icon-button sf-search-toggle"
              aria-label={searchOpen ? 'Fechar busca' : 'Buscar'}
              title={searchOpen ? 'Fechar busca' : 'Buscar'}
              aria-expanded={searchOpen}
              aria-controls="storefront-search"
              onClick={() => setSearchOpen((open) => !open)}
            >
              <Icon>{searchOpen ? 'close' : 'search'}</Icon>
            </button>
            <CommerceHeaderActions />
            <a
              className="sf-icon-button sf-account-action"
              href="/minha-conta"
              aria-label="Minha conta"
              title="Minha conta"
            >
              <Icon>person</Icon>
            </a>
          </div>
        </nav>
        {searchOpen && (
          <form
            id="storefront-search"
            className="sf-search"
            onSubmit={submitSearch}
            onKeyDown={(event) => {
              if (event.key === 'Escape') {
                setSearchOpen(false);
                searchButton.current?.focus();
              }
            }}
          >
            <label htmlFor="storefront-search-input">O que você procura?</label>
            <div>
              <input
                id="storefront-search-input"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                autoFocus
              />
              <button type="submit" aria-label="Pesquisar">
                <Icon>arrow_forward</Icon>
              </button>
            </div>
          </form>
        )}
      </header>
    </>
  );
}
