import { Field, PageHeader, Pagination, StatusBadge } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function CustomersPage() {
  const [name, setName] = useState('');
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ['customers', name, page],
    queryFn: ({ signal }) =>
      api.admin.listCustomers({ ...(name ? { name } : {}), page, size: 20 }, signal),
  });
  return (
    <>
      <PageHeader
        eyebrow="Relacionamento responsável"
        title="Clientes"
        description="Exibição mínima dos dados necessários ao atendimento."
      />
      <div className="sf-toolbar sf-surface">
        <Field label="Buscar por nome">
          <input
            value={name}
            onChange={(e) => {
              setName(e.target.value);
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
                <th>Nome</th>
                <th>Telefone</th>
                <th>Status</th>
                <th>Cadastro</th>
                <th>Ação</th>
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((c) => (
                <tr key={c.id}>
                  <td>
                    <strong>{c.fullName}</strong>
                  </td>
                  <td>{c.phone || '—'}</td>
                  <td>
                    <StatusBadge tone={c.active ? 'success' : 'neutral'}>
                      {c.active ? 'Ativo' : 'Inativo'}
                    </StatusBadge>
                  </td>
                  <td>{formatInstant(c.createdAt)}</td>
                  <td>
                    <Link to={`/customers/${c.id}`}>Detalhar</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="sf-card-list">
            {q.data.content.map((c) => (
              <article className="sf-mobile-row" key={c.id}>
                <header>
                  <strong>{c.fullName}</strong>
                  <StatusBadge tone={c.active ? 'success' : 'neutral'}>
                    {c.active ? 'Ativo' : 'Inativo'}
                  </StatusBadge>
                </header>
                <p>{c.phone || 'Telefone não informado'}</p>
                <Link to={`/customers/${c.id}`}>Ver cliente</Link>
              </article>
            ))}
          </div>
          <Pagination page={page} totalPages={q.data.totalPages} onChange={setPage} />
        </div>
      )}
    </>
  );
}
