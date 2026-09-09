import type { StorefrontFeaturedCategoryResponse } from '@space-fit/contracts';
import { type FormEvent, useState } from 'react';
import logo from '../../assets/images/logo-sem-fundo.png'
import { Icon } from '../Icon';

type StorefrontHeaderProps = {
  categories?: StorefrontFeaturedCategoryResponse[];
};

export function StorefrontHeader({ categories = [] }: StorefrontHeaderProps) {
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState('');

  function submitSearch(event: FormEvent) {
    event.preventDefault();
    const normalized = query.trim();
    if (normalized) window.location.assign(`/catalogo?q=${encodeURIComponent(normalized)}`);
  }

  return (
    <>
      <div className="sf-announcement">Enviamos para todo o Brasil</div>
      <header className="sf-header">
        <nav className="sf-navigation" aria-label="Navegação principal">
          <div className="sf-nav-links">
            <a href="/catalogo?sort=latest">Novo</a>
            {categories.filter((category) => category.parentId === null).map((category) => (
              <a href={category.publicPath} key={category.id}>
                {category.name}
              </a>
            ))}
          </div>
          <a className="sf-logo" href="/" aria-label="SPACE FIT — página inicial">
            <img src={logo} alt="SPACE FIT" className='sf-logo-img' height="80vh" />
          </a>
          <div className="sf-header-actions">
            <form className="sf-header-search" onSubmit={submitSearch}>
              <label className="sf-visually-hidden" htmlFor="desktop-storefront-search">
                Buscar na boutique
              </label>
              <Icon>search</Icon>
              <input
                id="desktop-storefront-search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Buscar na boutique..."
              />
            </form>
            <button
              type="button"
              className="sf-icon-button"
              aria-label="Buscar"
              aria-expanded={searchOpen}
              aria-controls="storefront-search"
              onClick={() => setSearchOpen((open) => !open)}
            >
              <Icon>search</Icon>
            </button>
            <a className="sf-icon-button" href="/favoritos" aria-label="Favoritos">
              <Icon>favorite</Icon>
            </a>
            <a className="sf-icon-button" href="/sacola" aria-label="Sacola de compras">
              <Icon>shopping_bag</Icon>
              <span className="sf-bag-count">0</span>
            </a>
            <a className="sf-icon-button" href="/minha-conta" aria-label="Minha conta">
              <Icon>person</Icon>
            </a>
          </div>
        </nav>
        {searchOpen && (
          <form id="storefront-search" className="sf-search" onSubmit={submitSearch}>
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
