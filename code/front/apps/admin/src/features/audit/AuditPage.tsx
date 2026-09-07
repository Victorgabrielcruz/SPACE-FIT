import { Field, PageHeader, Pagination, StatusBadge } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../app/providers/api';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function AuditPage() {
  const [resourceType, setResourceType] = useState('');
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ['audit', resourceType, page],
    queryFn: ({ signal }) =>
      api.admin.searchAuditLogs(
        { ...(resourceType ? { resourceType } : {}), page, size: 20 },
        signal,
      ),
  });
  return (
    <>
      <PageHeader
        eyebrow="Rastreabilidade"
        title="Trilha de auditoria"
        description="Registros imutáveis com correlation ID para suporte."
      />
      <div className="sf-toolbar sf-surface">
        <Field label="Tipo de recurso">
          <input
            value={resourceType}
            onChange={(e) => {
              setResourceType(e.target.value);
              setPage(0);
            }}
            placeholder="PRODUCT, STOCK, USER…"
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
                <th>Data/hora</th>
                <th>Ação</th>
                <th>Recurso</th>
                <th>Identificador</th>
                <th>Ator</th>
                <th>Correlação</th>
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((a) => (
                <tr key={a.id}>
                  <td>{formatInstant(a.timestamp)}</td>
                  <td>
                    <StatusBadge>{a.action}</StatusBadge>
                  </td>
                  <td>{a.resourceType}</td>
                  <td className="sf-code">{a.resourceId}</td>
                  <td className="sf-code">{a.userId ? `${a.userId.slice(0, 8)}…` : 'Sistema'}</td>
                  <td className="sf-code">{a.correlationId.slice(0, 8)}…</td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="sf-card-list">
            {q.data.content.map((a) => (
              <article className="sf-mobile-row" key={a.id}>
                <header>
                  <StatusBadge>{a.action}</StatusBadge>
                  <time>{formatInstant(a.timestamp)}</time>
                </header>
                <p>
                  {a.resourceType} · <span className="sf-code">{a.resourceId}</span>
                </p>
              </article>
            ))}
          </div>
          <Pagination page={page} totalPages={q.data.totalPages} onChange={setPage} />
        </div>
      )}
    </>
  );
}
