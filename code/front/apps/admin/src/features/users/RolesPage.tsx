import { PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { api } from '../../app/providers/api';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';

export function RolesPage() {
  const q = useQuery({ queryKey: ['roles'], queryFn: ({ signal }) => api.admin.listRoles(signal) });
  return (
    <>
      <PageHeader
        eyebrow="Consulta imutável"
        title="Roles e permissions"
        description="A matriz é somente leitura; o backend é a autoridade final."
      />
      {q.isLoading ? (
        <LoadingState />
      ) : q.error ? (
        <QueryError error={q.error} retry={() => void q.refetch()} />
      ) : !q.data?.length ? (
        <EmptyState />
      ) : (
        <div className="sf-stack">
          {q.data.map((role) => (
            <Surface key={role.code} style={{ padding: 20 }}>
              <h2>
                {role.code}{' '}
                <StatusBadge tone={role.active ? 'success' : 'neutral'}>
                  {role.active ? 'Ativa' : 'Futura'}
                </StatusBadge>
              </h2>
              <p>{role.description}</p>
              <div style={{ display: 'flex', gap: 7, flexWrap: 'wrap' }}>
                {role.permissions.map((p) => (
                  <StatusBadge key={p.code}>{p.code}</StatusBadge>
                ))}
              </div>
            </Surface>
          ))}
        </div>
      )}
    </>
  );
}
