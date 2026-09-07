import { PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function CustomerDetailPage() {
  const { customerId = '' } = useParams();
  const q = useQuery({
    queryKey: ['customer', customerId],
    queryFn: ({ signal }) => api.admin.getCustomer(customerId, signal),
  });
  if (q.isLoading) return <LoadingState />;
  if (q.error) return <QueryError error={q.error} retry={() => void q.refetch()} />;
  const c = q.data!;
  return (
    <>
      <PageHeader
        eyebrow="Atendimento"
        title={c.fullName}
        description="Perfil administrativo mínimo; endereços não fazem parte do DTO administrativo atual."
      />
      <Surface className="sf-detail-list">
        <div>
          <dt>Status</dt>
          <dd>
            <StatusBadge tone={c.active ? 'success' : 'neutral'}>
              {c.active ? 'Ativo' : 'Inativo'}
            </StatusBadge>
          </dd>
        </div>
        <div>
          <dt>Telefone</dt>
          <dd>{c.phone || 'Não informado'}</dd>
        </div>
        <div>
          <dt>ID do cliente</dt>
          <dd className="sf-code">{c.id}</dd>
        </div>
        <div>
          <dt>ID do usuário</dt>
          <dd className="sf-code">{c.userId}</dd>
        </div>
        <div>
          <dt>Criado em</dt>
          <dd>{formatInstant(c.createdAt)}</dd>
        </div>
        <div>
          <dt>Atualizado em</dt>
          <dd>{formatInstant(c.updatedAt)}</dd>
        </div>
      </Surface>
    </>
  );
}
