import { Icon } from '../Icon';

export function MobileNavigation() {
  return (
    <nav className="sf-mobile-nav" aria-label="Navegação rápida">
      <a href="/" aria-current="page">
        <Icon>cottage</Icon>
        <span>Início</span>
      </a>
      <a href="/catalogo">
        <Icon>grid_view</Icon>
        <span>Shop</span>
      </a>
      <a href="/#musas">
        <Icon>auto_awesome</Icon>
        <span>Musas</span>
      </a>
      <a href="/favoritos">
        <Icon>favorite</Icon>
        <span>Desejos</span>
      </a>
      <a href="/minha-conta">
        <Icon>person</Icon>
        <span>Conta</span>
      </a>
    </nav>
  );
}
