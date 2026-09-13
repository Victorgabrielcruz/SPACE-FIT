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

import '../styles/index.css';

export function App() {
  return (
    <div className="sf-page">
      <HomePage />
      <Footer />
      <MobileNavigation />
    </div>
  );
}
