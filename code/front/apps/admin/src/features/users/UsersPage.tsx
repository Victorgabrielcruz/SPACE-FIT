import { Field, PageHeader, Pagination, StatusBadge } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function UsersPage() {
  const [email, setEmail] = useState('');
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ['users', email, page],
    queryFn: ({ signal }) =>
      api.admin.listUsers({ ...(email ? { email } : {}), page, size: 20 }, signal),
  });
  return (
    <>
      <PageHeader
        eyebrow="Governança"
        title="Usuários e acessos"
        description="Status e permissões efetivas retornadas pela API."
      />
      <div className="sf-toolbar sf-surface">
        <Field label="Buscar por e-mail">
          <input
            type="search"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              setPage(0);
            }}
          />
        </Field>
      </div>
      {q.isLoading ? (
        <LoadingState />
      ) : q.error ? (
        <QueryError error={q.error} retry={() => void q.refetch()} />
      ) : !q.data?.content.length ? (
        <EmptyState />
      ) : (
        <div className="sf-table-wrap">
          <table className="sf-table">
            <thead>
              <tr>
                <th>E-mail</th>
                <th>Status</th>
                <th>Roles</th>
                <th>Permissions</th>
                <th>Último login</th>
                <th>Ação</th>
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((u) => (
                <tr key={u.id}>
                  <td>
                    <strong>{u.email}</strong>
                  </td>
                  <td>
                    <StatusBadge tone={u.active ? 'success' : 'neutral'}>
                      {u.active ? 'Ativo' : 'Inativo'}
                    </StatusBadge>
                  </td>
                  <td>{u.roles.join(', ')}</td>
                  <td>{u.permissions.length}</td>
                  <td>{formatInstant(u.lastLoginAt)}</td>
                  <td>
                    <Link to={`/users/${u.id}`}>Gerenciar</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="sf-card-list">
            {q.data.content.map((u) => (
              <article className="sf-mobile-row" key={u.id}>
                <header>
                  <strong>{u.email}</strong>
                  <StatusBadge tone={u.active ? 'success' : 'neutral'}>
                    {u.active ? 'Ativo' : 'Inativo'}
                  </StatusBadge>
                </header>
                <p>{u.roles.join(', ')}</p>
                <Link to={`/users/${u.id}`}>Gerenciar acesso</Link>
              </article>
            ))}
          </div>
          <Pagination page={page} totalPages={q.data.totalPages} onChange={setPage} />
        </div>
      )}
    </>
  );
}
