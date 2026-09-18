/**
 * App.tsx
 *
 * Casca (shell) raiz da aplicação da storefront: carrega os estilos globais,
 * envolve todas as páginas no container `.sf-page` e renderiza o rodapé, que
 * é o mesmo em qualquer página. O conteúdo específico da rota atual fica em
 * `pages/` — hoje só existe a página inicial (`HomePage`).
 */
import { Footer } from '../components/layout/Footer';
import { MobileNavigation } from '../components/layout/MobileNavigation';
import { HomePage } from '../pages/HomePage';
import { CheckoutPage } from '../pages/CheckoutPage';
import { OrderPaymentPage } from '../pages/OrderPaymentPage';
import { CatalogPage } from '../pages/CatalogPage';
import { ProductDetailPage } from '../pages/ProductDetailPage';
import { LoginPage } from '../pages/LoginPage';
import { FavoritesPage } from '../pages/FavoritesPage';
import { CartPage } from '../pages/CartPage';
import { AccountPage } from '../pages/AccountPage';

import '../styles/index.css';

export function App() {
  const path = window.location.pathname;
  const orderMatch = /^\/pedidos\/([0-9a-fA-F-]{36})$/.exec(path);
  const productMatch = /^\/produtos\/([0-9a-fA-F-]{36})$/.exec(path);
  const isLogin = path === '/login' || path === '/entrar';
  const page = isLogin ? (
    <LoginPage />
  ) : path === '/favoritos' ? (
    <FavoritesPage />
  ) : path === '/minha-conta' || path === '/conta' ? (
    <AccountPage />
  ) : path === '/sacola' ? (
    <CartPage />
  ) : productMatch ? (
    <ProductDetailPage productId={productMatch[1]!} />
  ) : orderMatch ? (
    <OrderPaymentPage orderId={orderMatch[1]!} />
  ) : path === '/checkout' ? (
    <CheckoutPage />
  ) : path === '/catalogo' ? (
    <CatalogPage />
  ) : (
    <HomePage />
  );
  return (
    <div className="sf-page">
      <div className="sf-page-transition" key={`${path}${window.location.search}`}>
        {page}
      </div>
      {!isLogin && <Footer />}
      {!isLogin && !productMatch && <MobileNavigation />}
    </div>
  );
}
