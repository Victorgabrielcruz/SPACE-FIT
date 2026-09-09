import { ApiClientError } from '@space-fit/api-client';
import type { AdminCategoryResponse, AdminCategoryTreeResponse } from '@space-fit/contracts';
import { Button, Modal, StatusBadge, Toast } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState } from 'react';
import { Link, NavLink, useSearchParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { CategoryFormModal, type CategoryFormValues } from './CategoryFormModal';

type TreeRow = { id: string; depth: number; order: number; rank: number };
type BlockedAction = { category: AdminCategoryResponse; operation: 'deactivate' | 'delete' };
type Notice = { tone: 'success' | 'error'; message: string };

function flattenTree(nodes: AdminCategoryTreeResponse[], depth = 0, counter = { value: 0 }): TreeRow[] {
  return nodes.flatMap((node, index) => [
    { id: node.id, depth, order: index + 1, rank: counter.value++ },
    ...flattenTree(node.children, depth + 1, counter),
  ]);
}

function errorMessage(error: Error | null, fallback: string) {
  if (!(error instanceof ApiClientError)) return fallback;
  const message = error.response?.message;
  if (message?.includes('associated products or subcategories')) {
    return 'A categoria possui produtos ou subcategorias vinculados e não pode ser excluída.';
  }
  if (message?.includes('active dependents')) {
    return 'Desative ou transfira os produtos e as subcategorias ativas antes de continuar.';
  }
  if (message?.includes('requires an active parent hierarchy')) {
    return 'Ative primeiro toda a hierarquia de categorias acima desta categoria.';
  }
  if (message?.includes('every sibling exactly once')) {
    return 'A ordem mudou no servidor. Atualize a página e tente novamente.';
  }
  return message ?? fallback;
}

export function CategoriesPage() {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const [params, setParams] = useSearchParams();
  const query = params.get('query') ?? '';
  const [search, setSearch] = useState(query);
  const [editing, setEditing] = useState<AdminCategoryResponse | null>(null);
  const [initialParentId, setInitialParentId] = useState('');
  const [formOpen, setFormOpen] = useState(false);
  const [pendingStatus, setPendingStatus] = useState<AdminCategoryResponse | null>(null);
  const [pendingDelete, setPendingDelete] = useState<AdminCategoryResponse | null>(null);
  const [blocked, setBlocked] = useState<BlockedAction | null>(null);
  const [draggedId, setDraggedId] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);

  useEffect(() => setSearch(query), [query]);
  useEffect(() => {
    const timer = window.setTimeout(() => {
      if (search.trim() === query) return;
      const next = new URLSearchParams(params);
      if (search.trim()) next.set('query', search.trim());
      else next.delete('query');
      setParams(next, { replace: true });
    }, 300);
    return () => window.clearTimeout(timer);
  }, [params, query, search, setParams]);
  useEffect(() => {
    if (!notice) return;
    const timer = window.setTimeout(() => setNotice(null), 5000);
    return () => window.clearTimeout(timer);
  }, [notice]);

  const list = useQuery({ queryKey: ['categories'], queryFn: ({ signal }) => api.admin.listCategories(signal) });
  const tree = useQuery({ queryKey: ['categories', 'tree'], queryFn: ({ signal }) => api.admin.getCategoryTree(signal) });
  const positions = useMemo(() => new Map(flattenTree(tree.data ?? []).map((row) => [row.id, row])), [tree.data]);
  const byId = useMemo(() => new Map(list.data?.map((item) => [item.id, item]) ?? []), [list.data]);
  const childrenByParent = useMemo(() => {
    const result = new Map<string, AdminCategoryResponse[]>();
    list.data?.forEach((item) => {
      if (!item.parentId) return;
      result.set(item.parentId, [...(result.get(item.parentId) ?? []), item]);
    });
    return result;
  }, [list.data]);
  const rows = useMemo(() => {
    const normalizedQuery = query.toLocaleLowerCase('pt-BR');
    return (list.data ?? [])
      .filter((category) => !normalizedQuery
        || category.name.toLocaleLowerCase('pt-BR').includes(normalizedQuery)
        || category.publicPath.toLocaleLowerCase('pt-BR').includes(normalizedQuery))
      .sort((left, right) => {
        const leftPosition = positions.get(left.id);
        const rightPosition = positions.get(right.id);
        if (!leftPosition || !rightPosition) return left.position - right.position;
        return leftPosition.rank - rightPosition.rank;
      });
  }, [list.data, positions, query]);

  const refresh = () => queryClient.invalidateQueries({ queryKey: ['categories'] });
  const save = useMutation({
    mutationFn: async (values: CategoryFormValues) => {
      const body = {
        name: values.name,
        description: values.description || null,
        imageUrl: values.imageFile ? null : values.imageUrl || null,
        imageAlt: values.imageFile ? null : values.imageAlt || null,
        parentId: values.parentId || null,
      };
      const saved = editing ? await api.admin.updateCategory(editing.id, body) : await api.admin.createCategory(body);
      return values.imageFile ? api.admin.uploadCategoryImage(saved.id, values.imageFile, values.imageAlt) : saved;
    },
    onSuccess: (saved) => {
      queryClient.setQueryData<AdminCategoryResponse[]>(['categories'], (current) => {
        if (!current) return [saved];
        return current.some((category) => category.id === saved.id)
          ? current.map((category) => category.id === saved.id ? saved : category)
          : [...current, saved];
      });
      setFormOpen(false);
      setEditing(null);
      setInitialParentId('');
      setNotice({ tone: 'success', message: editing ? 'Categoria atualizada com sucesso.' : 'Categoria criada com sucesso.' });
      void refresh();
    },
  });
  const changeStatus = useMutation({
    mutationFn: (category: AdminCategoryResponse) => api.admin.updateCategoryStatus(category.id, { active: !category.active }),
    onSuccess: (_, category) => {
      setPendingStatus(null);
      setNotice({ tone: 'success', message: category.active ? 'Categoria desativada.' : 'Categoria ativada.' });
      void refresh();
    },
  });
  const remove = useMutation({
    mutationFn: (category: AdminCategoryResponse) => api.admin.deleteCategory(category.id),
    onSuccess: (_, category) => {
      setPendingDelete(null);
      setNotice({ tone: 'success', message: `Categoria “${category.name}” excluída.` });
      void refresh();
    },
  });
  const reorder = useMutation({
    mutationFn: ({ parentId, orderedCategoryIds }: { parentId: string | null; orderedCategoryIds: string[] }) => api.admin.reorderCategories({ parentId, orderedCategoryIds }),
    onSuccess: () => {
      setNotice({ tone: 'success', message: 'Ordem das categorias atualizada.' });
      void refresh();
    },
    onError: (error) => setNotice({ tone: 'error', message: errorMessage(error, 'Não foi possível alterar a ordem.') }),
  });

  function openForm(category: AdminCategoryResponse | null = null, parentId = '') {
    save.reset();
    setEditing(category);
    setInitialParentId(parentId);
    setFormOpen(true);
  }

  function requestStatus(category: AdminCategoryResponse) {
    const activeChildren = (childrenByParent.get(category.id) ?? []).filter((child) => child.active);
    if (category.active && (category.activeProductCount > 0 || activeChildren.length > 0)) {
      setBlocked({ category, operation: 'deactivate' });
      return;
    }
    changeStatus.reset();
    setPendingStatus(category);
  }

  function requestDelete(category: AdminCategoryResponse) {
    if (category.productCount > 0 || (childrenByParent.get(category.id)?.length ?? 0) > 0) {
      setBlocked({ category, operation: 'delete' });
      return;
    }
    remove.reset();
    setPendingDelete(category);
  }

  function reorderedSiblings(sourceId: string, targetId: string) {
    const source = byId.get(sourceId);
    const target = byId.get(targetId);
    if (!source || !target || source.parentId !== target.parentId || sourceId === targetId) return null;
    const siblings = (list.data ?? []).filter((item) => item.parentId === source.parentId)
      .sort((left, right) => left.position - right.position || left.name.localeCompare(right.name, 'pt-BR'));
    const sourceIndex = siblings.findIndex((item) => item.id === sourceId);
    const targetIndex = siblings.findIndex((item) => item.id === targetId);
    const next = [...siblings];
    const [moved] = next.splice(sourceIndex, 1);
    if (!moved) return null;
    next.splice(targetIndex, 0, moved);
    return { parentId: source.parentId, orderedCategoryIds: next.map((item) => item.id) };
  }

  function moveByKeyboard(category: AdminCategoryResponse, direction: -1 | 1) {
    const siblings = (list.data ?? []).filter((item) => item.parentId === category.parentId)
      .sort((left, right) => left.position - right.position || left.name.localeCompare(right.name, 'pt-BR'));
    const sourceIndex = siblings.findIndex((item) => item.id === category.id);
    const target = siblings[sourceIndex + direction];
    if (!target) return;
    const payload = reorderedSiblings(category.id, target.id);
    if (payload) reorder.mutate(payload);
  }

  const allCategories = list.data ?? [];
  const rootCount = allCategories.filter((item) => !item.parentId && item.active).length;
  const subcategoryCount = allCategories.filter((item) => item.parentId).length;
  const productCount = allCategories.reduce((total, item) => total + item.productCount, 0);
  const blockedChildren = blocked ? (childrenByParent.get(blocked.category.id) ?? []) : [];

  return (
    <section className="sf-category-page sf-categories29">
      <header className="sf-categories29-heading">
        <div><span className="sf-eyebrow">Arquitetura de vendas & navegação</span><h1>Categorias do Catálogo</h1><p>Estrutura hierárquica do e-commerce e organização da boutique física.{list.data && <span> {rootCount} raízes ativas • {subcategoryCount} {subcategoryCount === 1 ? 'subcategoria' : 'subcategorias'} • {productCount} {productCount === 1 ? 'produto total' : 'produtos totais'}</span>}</p></div>
        {can('CATEGORY_CREATE') && <Button onClick={() => openForm()}><span className="material-symbols-outlined" aria-hidden="true">add</span>Nova categoria</Button>}
      </header>
      <nav className="sf-catalog-tabs" aria-label="Seções do catálogo"><NavLink to="/products"><span>Produtos</span></NavLink><NavLink to="/categories" end><span>Categorias</span></NavLink></nav>

      <div className="sf-categories29-toolbar"><label className="sf-catalog-search sf-category-search"><span className="material-symbols-outlined" aria-hidden="true">search</span><span className="sr-only">Pesquisar categorias</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Pesquisar por nome ou slug..." />{list.isFetching && !list.isLoading && <span className="sf-inline-spinner" aria-label="Pesquisando" />}</label>{query && <button className="sf-categories29-clear" onClick={() => setSearch('')}><span className="material-symbols-outlined" aria-hidden="true">close</span>Limpar pesquisa</button>}</div>
      <p className="sf-categories29-order-hint"><span className="material-symbols-outlined" aria-hidden="true">info</span>Arraste categorias do mesmo nível ou use os controles de ordem para reorganizar a exibição na loja.</p>

      {list.isLoading || tree.isLoading ? <LoadingState label="Carregando categorias" /> : list.error || tree.error ? <QueryError error={(list.error ?? tree.error)!} retry={() => { void list.refetch(); void tree.refetch(); }} /> : !rows.length ? <EmptyState title={query ? 'Nenhuma categoria encontrada' : 'Nenhuma categoria cadastrada'} description={query ? 'Tente outro termo ou limpe a pesquisa.' : 'Crie a primeira categoria para organizar o catálogo.'} /> : (
        <div className="sf-category-table-wrap"><table className="sf-category-table"><thead><tr><th>Ordem</th><th>Nome da categoria</th><th>Slug público</th><th>Categoria pai</th><th>Produtos</th><th>Status</th><th>Ações</th></tr></thead><tbody>{rows.map((category) => {
          const position = positions.get(category.id);
          const siblings = allCategories.filter((item) => item.parentId === category.parentId).sort((left, right) => left.position - right.position);
          const siblingIndex = siblings.findIndex((item) => item.id === category.id);
          const canReorder = !query && can('CATEGORY_UPDATE') && !reorder.isPending;
          return <tr key={category.id} draggable={canReorder} className={draggedId === category.id ? 'is-dragging' : ''} onDragStart={() => setDraggedId(category.id)} onDragEnd={() => setDraggedId(null)} onDragOver={(event) => { if (canReorder) event.preventDefault(); }} onDrop={() => { if (!draggedId) return; const payload = reorderedSiblings(draggedId, category.id); setDraggedId(null); if (payload) reorder.mutate(payload); }}>
            <td data-label="Ordem"><div className="sf-category-order"><span className="material-symbols-outlined" aria-hidden="true">{position?.depth ? 'subdirectory_arrow_right' : 'drag_indicator'}</span><strong>{position?.order ?? category.position + 1}</strong>{canReorder && <span className="sf-category-order-buttons"><button onClick={() => moveByKeyboard(category, -1)} disabled={siblingIndex <= 0} aria-label={`Mover ${category.name} para cima`} title="Mover para cima"><span className="material-symbols-outlined" aria-hidden="true">keyboard_arrow_up</span></button><button onClick={() => moveByKeyboard(category, 1)} disabled={siblingIndex < 0 || siblingIndex >= siblings.length - 1} aria-label={`Mover ${category.name} para baixo`} title="Mover para baixo"><span className="material-symbols-outlined" aria-hidden="true">keyboard_arrow_down</span></button></span>}</div></td>
            <td data-label="Categoria"><div className="sf-category-name" style={{ paddingLeft: `${(position?.depth ?? 0) * 22}px` }}>{category.imageUrl ? <img className="sf-category-thumb" src={category.imageUrl} alt="" /> : <span className="material-symbols-outlined" aria-hidden="true">{position?.depth ? 'label' : 'folder'}</span>}<span><strong>{category.name}</strong>{category.description && <small>{category.description}</small>}</span></div></td>
            <td data-label="Slug público"><code>{category.publicPath}</code></td>
            <td data-label="Categoria pai">{category.parentId ? <span className="sf-category-parent"><span className="material-symbols-outlined" aria-hidden="true">folder</span>{byId.get(category.parentId)?.name ?? 'Indisponível'}</span> : 'Raiz'}</td>
            <td data-label="Produtos"><Link className="sf-category-product-count" to={`/products?categoryId=${category.id}`} aria-label={`Ver ${category.productCount} produtos de ${category.name}`}>{category.productCount}</Link></td>
            <td data-label="Status"><StatusBadge tone={category.active ? 'success' : 'neutral'}>{category.active ? 'Ativo' : 'Inativo'}</StatusBadge></td>
            <td data-label="Ações"><div className="sf-categories29-actions">{can('CATEGORY_UPDATE') && <button onClick={() => openForm(category)} aria-label={`Editar ${category.name}`} title="Editar"><span className="material-symbols-outlined" aria-hidden="true">edit</span></button>}{can('CATEGORY_CREATE') && !category.parentId && <button onClick={() => openForm(null, category.id)} aria-label={`Adicionar subcategoria em ${category.name}`} title="Adicionar subcategoria"><span className="material-symbols-outlined" aria-hidden="true">add_circle</span></button>}{can(category.active ? 'CATEGORY_DEACTIVATE' : 'CATEGORY_ACTIVATE') && <button onClick={() => requestStatus(category)} aria-label={`${category.active ? 'Desativar' : 'Ativar'} ${category.name}`} title={category.active ? 'Desativar' : 'Ativar'}><span className="material-symbols-outlined" aria-hidden="true">{category.active ? 'toggle_on' : 'toggle_off'}</span></button>}{can('CATEGORY_DELETE') && <button className="is-danger" onClick={() => requestDelete(category)} aria-label={`Excluir ${category.name}`} title="Excluir"><span className="material-symbols-outlined" aria-hidden="true">delete</span></button>}</div></td>
          </tr>;
        })}</tbody></table></div>
      )}

      <div className="sf-categories29-footer">Mostrando {rows.length} de {allCategories.length} categorias estruturais da SPACE FIT <span>Modo de visualização: <strong>Árvore completa</strong></span></div>

      <CategoryFormModal open={formOpen} category={editing} initialParentId={initialParentId} categories={allCategories} saving={save.isPending} error={save.error} canUploadImage={can('CATEGORY_UPDATE')} onClose={() => { if (!save.isPending) { setFormOpen(false); save.reset(); } }} onSubmit={(values) => save.mutate(values)} />
      <Modal open={Boolean(pendingStatus)} title={pendingStatus?.active ? 'Desativar categoria' : 'Ativar categoria'} onClose={() => { if (!changeStatus.isPending) setPendingStatus(null); }} actions={<><Button variant="secondary" onClick={() => setPendingStatus(null)} disabled={changeStatus.isPending}>Cancelar</Button><Button variant={pendingStatus?.active ? 'danger' : 'primary'} busy={changeStatus.isPending} onClick={() => pendingStatus && changeStatus.mutate(pendingStatus)}>Confirmar</Button></>}><p>{pendingStatus?.active ? `“${pendingStatus.name}” deixará de aparecer nos canais de venda.` : `“${pendingStatus?.name}” voltará a aparecer quando toda a hierarquia estiver ativa.`}</p>{changeStatus.error && <div className="sf-alert" role="alert">{errorMessage(changeStatus.error, 'Não foi possível alterar o status.')}</div>}</Modal>
      <Modal open={Boolean(pendingDelete)} title="Excluir categoria" onClose={() => { if (!remove.isPending) setPendingDelete(null); }} actions={<><Button variant="secondary" onClick={() => setPendingDelete(null)} disabled={remove.isPending}>Cancelar</Button><Button variant="danger" busy={remove.isPending} onClick={() => pendingDelete && remove.mutate(pendingDelete)}>Excluir categoria</Button></>}><p>A categoria <strong>{pendingDelete?.name}</strong> não possui produtos nem subcategorias. A exclusão é permanente e só ocorrerá após a confirmação do servidor.</p>{remove.error && <div className="sf-alert" role="alert">{errorMessage(remove.error, 'Não foi possível excluir a categoria.')}</div>}</Modal>
      <Modal open={Boolean(blocked)} title={`Não é possível ${blocked?.operation === 'delete' ? 'excluir' : 'desativar'} esta categoria diretamente`} onClose={() => setBlocked(null)} actions={<><Button variant="secondary" onClick={() => setBlocked(null)}>Entendido / Fechar</Button>{blocked && blocked.category.productCount > 0 && <Link className="sf-button sf-button--primary" to={`/products?categoryId=${blocked.category.id}`} onClick={() => setBlocked(null)}>Ver produtos vinculados</Link>}</>}>
        {blocked && <div className="sf-blocked-message"><span className="material-symbols-outlined" aria-hidden="true">shield_lock</span><div><strong>Categoria alvo: {blocked.category.name}</strong><p>A categoria possui <strong>{blocked.category.productCount} produto(s)</strong> vinculado(s) e <strong>{blockedChildren.length} subcategoria(s)</strong>. Transfira ou desative as dependências antes para preservar o catálogo e o histórico de pedidos.</p></div></div>}
      </Modal>
      {notice && <Toast tone={notice.tone} message={notice.message} onClose={() => setNotice(null)} />}
    </section>
  );
}
