import { ApiClientError } from '@space-fit/api-client';
import { Button, Field, PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';

export function CategoriesPage() {
  const { can } = useAuth();
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [parentId, setParentId] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const list = useQuery({
    queryKey: ['categories'],
    queryFn: ({ signal }) => api.admin.listCategories(signal),
  });
  const save = useMutation({
    mutationFn: () => {
      const body = { name, description: description || null, parentId: parentId || null };
      return editingId ? api.admin.updateCategory(editingId, body) : api.admin.createCategory(body);
    },
    onSuccess: () => {
      setName('');
      setDescription('');
      setParentId('');
      setEditingId(null);
      void qc.invalidateQueries({ queryKey: ['categories'] });
    },
  });
  const changeStatus = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) =>
      api.admin.updateCategoryStatus(id, { active }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['categories'] }),
  });
  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }
  function edit(category: NonNullable<typeof list.data>[number]) {
    setEditingId(category.id);
    setName(category.name);
    setDescription(category.description ?? '');
    setParentId(category.parentId ?? '');
  }
  return (
    <>
      <PageHeader
        eyebrow="Estrutura do catálogo"
        title="Categorias"
        description="Hierarquia, visibilidade e status conforme o domínio Catalog."
      />
      {changeStatus.error && <QueryError error={changeStatus.error} />}
      <div className="sf-grid-two">
        <div>
          {list.isLoading ? (
            <LoadingState />
          ) : list.error ? (
            <QueryError error={list.error} retry={() => void list.refetch()} />
          ) : !list.data?.length ? (
            <EmptyState />
          ) : (
            <div className="sf-table-wrap">
              <table className="sf-table">
                <thead>
                  <tr>
                    <th>Nome</th>
                    <th>Categoria pai</th>
                    <th>Status</th>
                    <th>Visibilidade</th>
                    <th>
                      <span className="sr-only">Ações</span>
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {list.data.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <strong>{c.name}</strong>
                        <br />
                        <small>{c.description}</small>
                      </td>
                      <td>{c.parentId ? 'Vinculada' : 'Raiz'}</td>
                      <td>
                        <StatusBadge tone={c.active ? 'success' : 'neutral'}>
                          {c.active ? 'Ativa' : 'Inativa'}
                        </StatusBadge>
                      </td>
                      <td>{c.publiclyVisible ? 'Pública' : 'Interna'}</td>
                      <td>
                        <div className="sf-row-actions">
                          {can('CATEGORY_UPDATE') && (
                            <Button variant="ghost" onClick={() => edit(c)}>
                              Editar
                            </Button>
                          )}
                          {can(c.active ? 'CATEGORY_DEACTIVATE' : 'CATEGORY_ACTIVATE') && (
                            <Button
                              variant="secondary"
                              busy={changeStatus.isPending && changeStatus.variables?.id === c.id}
                              onClick={() => changeStatus.mutate({ id: c.id, active: !c.active })}
                            >
                              {c.active ? 'Desativar' : 'Ativar'}
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <div className="sf-card-list">
                {list.data.map((c) => (
                  <article className="sf-mobile-row" key={c.id}>
                    <header>
                      <strong>{c.name}</strong>
                      <StatusBadge tone={c.active ? 'success' : 'neutral'}>
                        {c.active ? 'Ativa' : 'Inativa'}
                      </StatusBadge>
                    </header>
                    <p>{c.description || 'Sem descrição'}</p>
                    <div className="sf-row-actions">
                      {can('CATEGORY_UPDATE') && (
                        <Button variant="ghost" onClick={() => edit(c)}>
                          Editar
                        </Button>
                      )}
                      {can(c.active ? 'CATEGORY_DEACTIVATE' : 'CATEGORY_ACTIVATE') && (
                        <Button
                          variant="secondary"
                          onClick={() => changeStatus.mutate({ id: c.id, active: !c.active })}
                        >
                          {c.active ? 'Desativar' : 'Ativar'}
                        </Button>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            </div>
          )}
        </div>
        {(can('CATEGORY_CREATE') || (editingId && can('CATEGORY_UPDATE'))) && (
          <form onSubmit={submit}>
            <Surface className="sf-form" style={{ gridTemplateColumns: '1fr' }}>
              <h2>{editingId ? 'Editar categoria' : 'Nova categoria'}</h2>
              <Field label="Nome">
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  maxLength={120}
                  required
                />
              </Field>
              <Field label="Categoria pai">
                <select value={parentId} onChange={(e) => setParentId(e.target.value)}>
                  <option value="">Nenhuma (categoria raiz)</option>
                  {list.data
                    ?.filter((c) => c.id !== editingId)
                    .map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                </select>
              </Field>
              <Field label="Descrição">
                <textarea
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  maxLength={500}
                />
              </Field>
              {save.isError && (
                <div className="sf-alert" role="alert">
                  {save.error instanceof ApiClientError
                    ? save.error.response?.message
                    : 'Falha de rede.'}
                </div>
              )}
              <Button type="submit" busy={save.isPending}>
                {editingId ? 'Salvar alterações' : 'Criar categoria'}
              </Button>
              {editingId && (
                <Button
                  type="button"
                  variant="secondary"
                  onClick={() => {
                    setEditingId(null);
                    setName('');
                    setDescription('');
                    setParentId('');
                  }}
                >
                  Cancelar
                </Button>
              )}
            </Surface>
          </form>
        )}
      </div>
    </>
  );
}
