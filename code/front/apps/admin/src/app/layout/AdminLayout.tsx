import type { PermissionCode } from '@space-fit/contracts';
import { IconButton } from '@space-fit/ui';
import { useEffect, useRef, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { AppErrorBoundary } from '../../components/AppErrorBoundary';
import { OUSE_FLOW_LOGO_URL } from '../../assets/brand';
import { useAuth } from '../providers/AuthProvider';
import { NotificationPopover } from './NotificationPopover';
import { HelpPopover } from './HelpPopover';
import { pageHelpFor } from './page-help';

type NavigationItem = {
  to: string;
  label: string;
  icon: string;
  section?: string;
  permission?: PermissionCode;
};

const navigation: NavigationItem[] = [
  { to: '/', label: 'Visão Geral', icon: 'dashboard', section: 'Gestão & Operações' },
  { to: '/products', label: 'Catálogo', icon: 'styler', permission: 'CATALOG_READ' },
  { to: '/stock', label: 'Estoque', icon: 'inventory_2', permission: 'STOCK_READ' },
  { to: '/orders', label: 'Pedidos', icon: 'shopping_bag', permission: 'ORDER_READ_ALL' },
  { to: '/sales/new', label: 'Venda no Balcão', icon: 'point_of_sale', permission: 'SALE_CREATE' },
  { to: '/payments', label: 'Pagamentos', icon: 'payments', permission: 'PAYMENT_READ' },
  { to: '/reports', label: 'Relatórios', icon: 'query_stats', permission: 'REPORT_READ' },
  { to: '/customers', label: 'Clientes', icon: 'group', permission: 'CUSTOMER_READ_ALL' },
  {
    to: '/users',
    label: 'Usuários',
    icon: 'admin_panel_settings',
    section: 'Administração',
    permission: 'USER_MANAGE',
  },
  { to: '/audit', label: 'Auditoria', icon: 'history_toggle_off', permission: 'AUDIT_READ' },
  { to: '/storefront-content', label: 'Conteúdo da Loja', icon: 'view_quilt', permission: 'STOREFRONT_CONTENT_READ' },
];

export function AdminLayout() {
  const { can, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const sidebarRef = useRef<HTMLElement>(null);
  const location = useLocation();
  const dashboardContext = location.pathname === '/';
  const stockContext = location.pathname.startsWith('/stock') || location.pathname.startsWith('/labels');
  const pageHelp = pageHelpFor(location.pathname);
  const catalogContext =
    location.pathname.startsWith('/products') ||
    location.pathname.startsWith('/categories') ||
    stockContext;
  const storefrontContext = location.pathname.startsWith('/storefront-content');

  useEffect(() => {
    if (!open) return;
    const focusable = sidebarRef.current?.querySelectorAll<HTMLElement>(
      'a[href], button:not([disabled])',
    );
    focusable?.[0]?.focus();
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setOpen(false);
        document.querySelector<HTMLButtonElement>('.sf-menu')?.focus();
        return;
      }
      if (event.key !== 'Tab' || !focusable?.length) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last?.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first?.focus();
      }
    }
    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [open]);

  function closeMenu() {
    setOpen(false);
    document.querySelector<HTMLButtonElement>('.sf-menu')?.focus();
  }
  return (
    <div className="sf-shell">
      <a className="sf-skip" href="#main">
        Pular para o conteúdo
      </a>
      <aside
        ref={sidebarRef}
        className={`sf-sidebar ${open ? 'is-open' : ''}`}
        aria-label="Navegação administrativa"
      >
        <div className="sf-brand">
          <img src={OUSE_FLOW_LOGO_URL} alt="OUSE FLOW" />
          <small>{catalogContext ? 'BOUTIQUE BACKOFFICE' : storefrontContext ? 'EDITORIAL COMMERCE' : 'BACKOFFICE LUXO'}</small>
        </div>
        <nav>
          {navigation
            .filter((item) => !item.permission || can(item.permission))
            .map((item) => (
              <div className="sf-nav-entry" key={item.to}>
                {item.section && (
                  <span className="sf-nav-section">
                    {catalogContext && item.to === '/' ? 'Menu Operacional' : item.section}
                  </span>
                )}
                <NavLink
                  end={item.to === '/'}
                  to={item.to}
                  className={({ isActive }) =>
                    isActive ||
                    (item.to === '/products' && catalogContext && !stockContext) ||
                    (item.to === '/stock' && stockContext)
                      ? 'active'
                      : undefined
                  }
                  onClick={closeMenu}
                >
                  <span className="material-symbols-outlined" aria-hidden="true">
                    {item.icon}
                  </span>
                  {item.label}
                </NavLink>
              </div>
            ))}
        </nav>
        <div className="sf-owner">
          {catalogContext ? (
            <>
              <i aria-hidden="true">CF</i>
              <span>Camila Fontes<small>OWNER</small></span>
            </>
          ) : (
            <>
              <span>Moda Feminina Ativa</span>
              <small>Unidade Matriz SP</small>
            </>
          )}
        </div>
      </aside>
      <div
        className={`sf-workspace ${catalogContext ? 'is-catalog-context' : ''} ${dashboardContext ? 'is-dashboard-context' : ''}`}
      >
        <header className="sf-topbar">
          <IconButton
            className="sf-menu"
            aria-label={open ? 'Fechar menu' : 'Abrir menu'}
            aria-expanded={open}
            onClick={() => setOpen((value) => !value)}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              menu
            </span>
          </IconButton>
          <div className="sf-crumb">
            <strong>{catalogContext || stockContext ? 'Administração' : 'OUSE FLOW'}</strong>
            <span>›</span>{stockContext ? 'Estoque' : catalogContext ? 'Catálogo' : 'Administração'}
          </div>
          <button className="sf-global-search">
            <span className="material-symbols-outlined" aria-hidden="true">
              search
            </span>
            <span>Buscar produto, pedido, cliente...</span>
            <kbd>CTRL+K</kbd>
          </button>
          <NotificationPopover />
          <HelpPopover content={pageHelp} />
          <button className="sf-profile" onClick={() => void logout()} title="Sair">
            {!catalogContext && <span><strong>Camila Fontes</strong><small>Proprietária (OWNER)</small></span>}
            <i className="material-symbols-outlined" aria-hidden="true">
              person
            </i>
          </button>
        </header>
        <main id="main" className="sf-main">
          <AppErrorBoundary resetKey={location.pathname}>
            <Outlet />
          </AppErrorBoundary>
        </main>
      </div>
      {open && <button className="sf-scrim" aria-label="Fechar menu" onClick={closeMenu} />}
    </div>
  );
}
