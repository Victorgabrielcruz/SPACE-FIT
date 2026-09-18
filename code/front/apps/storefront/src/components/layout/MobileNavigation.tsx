import { Icon } from '../Icon';

export function MobileNavigation() {
  const path = window.location.pathname;
  return (
    <nav className="sf-mobile-nav" aria-label="Navegação rápida">
      <a href="/" aria-current={path === '/' ? 'page' : undefined}>
        <Icon>cottage</Icon>
        <span>Início</span>
      </a>
      <a href="/catalogo" aria-current={path === '/catalogo' ? 'page' : undefined}>
        <Icon>grid_view</Icon>
        <span>Shop</span>
      </a>
      <a href="/#musas">
        <Icon>auto_awesome</Icon>
        <span>Musas</span>
      </a>
      <a href="/favoritos" aria-current={path === '/favoritos' ? 'page' : undefined}>
        <Icon>favorite</Icon>
        <span>Desejos</span>
      </a>
      <a href="/minha-conta" aria-current={path === '/minha-conta' ? 'page' : undefined}>
        <Icon>person</Icon>
        <span>Conta</span>
      </a>
    </nav>
  );
}
