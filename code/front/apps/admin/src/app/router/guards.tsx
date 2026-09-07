import type { PermissionCode } from '@space-fit/contracts';
import { DataState } from '@space-fit/ui';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../providers/AuthProvider';
import { QueryError } from '../../components/AsyncState';

export function RequireSession() {
  const auth = useAuth();
  const location = useLocation();
  if (auth.isLoading)
    return (
      <main className="sf-standalone">
        <DataState
          kind="loading"
          title="Verificando sessão"
          description="Conectando ao ambiente seguro da SPACE FIT."
        />
      </main>
    );
  if (auth.error)
    return (
      <main className="sf-standalone">
        <QueryError error={auth.error} retry={() => void auth.refresh()} />
      </main>
    );
  if (!auth.session?.authenticated)
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <Outlet />;
}
export function RequirePermission({ permission }: { permission: PermissionCode }) {
  const { can } = useAuth();
  return can(permission) ? (
    <Outlet />
  ) : (
    <DataState
      kind="denied"
      title="Acesso restrito"
      description="Sua conta não possui a permissão necessária. O backend continuará validando qualquer tentativa de operação."
    />
  );
}
