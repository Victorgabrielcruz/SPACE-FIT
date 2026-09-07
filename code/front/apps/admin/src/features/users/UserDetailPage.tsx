import { ApiClientError } from '@space-fit/api-client';
import type { RoleCode } from '@space-fit/contracts';
import { Button, PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function UserDetailPage() {
  const { userId = '' } = useParams();
  const qc = useQueryClient();
  const q = useQuery({
    queryKey: ['user', userId],
    queryFn: ({ signal }) => api.admin.getUser(userId, signal),
  });
  const roles = useQuery({
    queryKey: ['roles'],
    queryFn: ({ signal }) => api.admin.listRoles(signal),
  });
  const [selected, setSelected] = useState<RoleCode[]>([]);
  useEffect(() => {
    if (q.data) setSelected(q.data.roles.filter((r) => r === 'OWNER' || r === 'CUSTOMER'));
  }, [q.data]);
  const saveRoles = useMutation({
    mutationFn: () => api.admin.replaceUserRoles(userId, { roles: selected }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['user', userId] });
      void qc.invalidateQueries({ queryKey: ['users'] });
    },
  });
  const status = useMutation({
    mutationFn: () => api.admin.updateUserStatus(userId, { active: !q.data?.active }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['user', userId] });
      void qc.invalidateQueries({ queryKey: ['users'] });
    },
  });
  if (q.isLoading) return <LoadingState />;
  if (q.error) return <QueryError error={q.error} retry={() => void q.refetch()} />;
  const u = q.data!;
  function toggle(role: RoleCode) {
    setSelected((v) => (v.includes(role) ? v.filter((x) => x !== role) : [...v, role]));
  }
  const mutationError = saveRoles.error || status.error;
  return (
    <>
      <PageHeader
        eyebrow="Usuário administrativo"
        title={u.email}
        description="Roles futuras não são atribuíveis no MVP."
        actions={
          <StatusBadge tone={u.active ? 'success' : 'neutral'}>
            {u.active ? 'Ativo' : 'Inativo'}
          </StatusBadge>
        }
      />
      <div className="sf-grid-two">
        <Surface className="sf-detail-list">
          <div>
            <dt>Último login</dt>
            <dd>{formatInstant(u.lastLoginAt)}</dd>
          </div>
          <div>
            <dt>Atualizado</dt>
            <dd>{formatInstant(u.updatedAt)}</dd>
          </div>
          <div>
            <dt>Permissions efetivas</dt>
            <dd>{u.permissions.length}</dd>
          </div>
          <div>
            <dt>Versão</dt>
            <dd>{u.version}</dd>
          </div>
        </Surface>
        <Surface className="sf-form" style={{ gridTemplateColumns: '1fr' }}>
          <h2>Roles permitidas</h2>
          {roles.data
            ?.filter((r) => r.active && (r.code === 'OWNER' || r.code === 'CUSTOMER'))
            .map((r) => (
              <label
                key={r.code}
                style={{ display: 'flex', gap: 10, alignItems: 'center', minHeight: 44 }}
              >
                <input
                  style={{ width: 20, minHeight: 20 }}
                  type="checkbox"
                  checked={selected.includes(r.code)}
                  onChange={() => toggle(r.code)}
                />
                <span>
                  <strong>{r.code}</strong>
                  <small style={{ display: 'block' }}>{r.description}</small>
                </span>
              </label>
            ))}
          {mutationError && (
            <div className="sf-alert" role="alert">
              {mutationError instanceof ApiClientError
                ? mutationError.response?.message
                : 'Falha de rede.'}
            </div>
          )}
          <Button
            busy={saveRoles.isPending}
            onClick={() => saveRoles.mutate()}
            disabled={!selected.length}
          >
            Salvar roles
          </Button>
          <Button
            variant={u.active ? 'danger' : 'secondary'}
            busy={status.isPending}
            onClick={() => status.mutate()}
          >
            {u.active ? 'Desativar usuário' : 'Ativar usuário'}
          </Button>
          <Link to="/roles">Consultar matriz de permissions</Link>
        </Surface>
      </div>
    </>
  );
}
