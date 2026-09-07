import type { PermissionCode } from '@space-fit/contracts';
import { Button, IconButton } from '@space-fit/ui';
import { useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../providers/AuthProvider';
import { AppErrorBoundary } from '../../components/AppErrorBoundary';

const nav: Array<{ to: string; label: string; icon: string; permission?: PermissionCode }> = [
  { to: '/', label: 'Visão geral', icon: '▦' },
  { to: '/products', label: 'Catálogo', icon: '◇', permission: 'CATALOG_READ' },
  { to: '/categories', label: 'Categorias', icon: '◫', permission: 'CATALOG_READ' },
  { to: '/stock', label: 'Estoque', icon: '▤', permission: 'STOCK_READ' },
  { to: '/labels', label: 'Etiquetas', icon: '⌑', permission: 'CATALOG_READ' },
  { to: '/orders', label: 'Pedidos', icon: '□', permission: 'ORDER_READ_ALL' },
  { to: '/sales/new', label: 'Venda no balcão', icon: '◫', permission: 'SALE_CREATE' },
  { to: '/payments', label: 'Pagamentos', icon: '◉', permission: 'PAYMENT_READ' },
  { to: '/reports', label: 'Relatórios', icon: '⌁', permission: 'REPORT_READ' },
  { to: '/customers', label: 'Clientes', icon: '♧', permission: 'CUSTOMER_READ_ALL' },
  { to: '/users', label: 'Usuários', icon: '◎', permission: 'USER_MANAGE' },
  { to: '/roles', label: 'Roles', icon: '⌘', permission: 'USER_MANAGE' },
  { to: '/audit', label: 'Auditoria', icon: '↶', permission: 'AUDIT_READ' },
];
export function AdminLayout() {
  const { can, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const loc = useLocation();
  return (
    <div className="sf-shell">
      <a className="sf-skip" href="#main">
        Pular para o conteúdo
      </a>
      <aside
        className={`sf-sidebar ${open ? 'is-open' : ''}`}
        aria-label="Navegação administrativa"
      >
        <div className="sf-brand">
          <span className="sf-brand-mark">SF</span>
          <span>
            SPACE FIT<small>BOUTIQUE BACKOFFICE</small>
          </span>
        </div>
        <nav>
          {nav
            .filter((x) => !x.permission || can(x.permission))
            .map((x) => (
              <NavLink key={x.to} end={x.to === '/'} to={x.to} onClick={() => setOpen(false)}>
                <span aria-hidden="true">{x.icon}</span>
                {x.label}
              </NavLink>
            ))}
        </nav>
        <div className="sf-owner">
          <span>Proprietária</span>
          <small>Ambiente seguro</small>
        </div>
      </aside>
      <div className="sf-workspace">
        <header className="sf-topbar">
          <IconButton
            className="sf-menu"
            aria-label="Abrir menu"
            onClick={() => setOpen((v) => !v)}
          >
            ☰
          </IconButton>
          <div className="sf-crumb">
            Administração <span>/</span>{' '}
            {nav.find((x) => x.to === loc.pathname)?.label ?? 'Operação'}
          </div>
          <div className="sf-env">Ambiente Produção · Pagamento Fake</div>
          <Button variant="ghost" onClick={() => void logout()}>
            Sair
          </Button>
        </header>
        <main id="main" className="sf-main">
          <AppErrorBoundary resetKey={loc.pathname}>
            <Outlet />
          </AppErrorBoundary>
        </main>
      </div>
      {open && (
        <button className="sf-scrim" aria-label="Fechar menu" onClick={() => setOpen(false)} />
      )}
    </div>
  );
}
