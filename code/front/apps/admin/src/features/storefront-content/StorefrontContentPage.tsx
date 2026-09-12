import type {
  ContentLinkRequest,
  HeroAdminResponse,
  HomeConfigurationAdminResponse,
  MusaFitAdminResponse,
  PublicationRequest,
  StorefrontHomeResponse,
  StorefrontMediaAdminResponse,
} from '@space-fit/contracts';
import { ApiClientError } from '@space-fit/api-client';
import { Button, Field, Modal, StatusBadge, Toast } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';

import {
  sectionNames,
  statusNames,
  selectionWindowNames,
  isoFromLocal,
  errorText,
  statusTone,
  previewWarningText,
  type Notice,
} from './content-helpers';
import { ContentLinkFields, MediaSelect, PublicationControls } from './ContentFields';
import { MusaEditor } from './MusaEditor';

export function StorefrontContentPage() {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const [notice, setNotice] = useState<Notice | null>(null);
  const [heroId, setHeroId] = useState<string | null>(null);
  const [musaId, setMusaId] = useState<string | null>(null);
  const [previewAt, setPreviewAt] = useState('');
  const [mediaToDelete, setMediaToDelete] = useState<string | null>(null);
	const [musaToDelete, setMusaToDelete] = useState<MusaFitAdminResponse | null>(null);
  const [activePanel, setActivePanel] = useState<
    'home' | 'hero' | 'musas' | 'categories' | 'media'
  >('home');
  const [sectionDraft, setSectionDraft] = useState<HomeConfigurationAdminResponse['sections']>([]);
  const [featuredDraft, setFeaturedDraft] = useState<string[]>([]);

  const configuration = useQuery({
    queryKey: ['storefront-content', 'home'],
    queryFn: ({ signal }) => api.admin.getStorefrontHomeConfiguration(signal),
  });
  const heroes = useQuery({
    queryKey: ['storefront-content', 'heroes'],
    queryFn: ({ signal }) => api.admin.listHeroes(signal),
  });
  const musas = useQuery({
    queryKey: ['storefront-content', 'musas'],
    queryFn: ({ signal }) => api.admin.listMusaFit(signal),
  });
  const media = useQuery({
    queryKey: ['storefront-content', 'media'],
    queryFn: ({ signal }) => api.admin.listStorefrontMedia(signal),
  });
  const categories = useQuery({
    queryKey: ['categories'],
    queryFn: ({ signal }) => api.admin.listCategories(signal),
  });
  const products = useQuery({
    queryKey: ['storefront-content', 'products'],
    queryFn: ({ signal }) => api.admin.listProducts({ active: true, size: 100 }, signal),
  });
  const preview = useQuery({
    queryKey: ['storefront-content', 'preview', previewAt],
    queryFn: ({ signal }) =>
      api.admin.previewStorefrontHome(isoFromLocal(previewAt) ?? undefined, signal),
  });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['storefront-content'] });
  const refreshPreview = () =>
    queryClient.invalidateQueries({ queryKey: ['storefront-content', 'preview'] });
  const syncHomeConfiguration = (value: HomeConfigurationAdminResponse) => {
    queryClient.setQueryData(['storefront-content', 'home'], value);
    void refreshPreview();
  };
  const syncHero = (value: HeroAdminResponse) => {
    queryClient.setQueryData<HeroAdminResponse[]>(
      ['storefront-content', 'heroes'],
      (current = []) =>
        current.some((item) => item.id === value.id)
          ? current.map((item) => (item.id === value.id ? value : item))
          : [...current, value],
    );
    void refreshPreview();
  };
  const syncMusa = (value: MusaFitAdminResponse) => {
    queryClient.setQueryData<MusaFitAdminResponse[]>(
      ['storefront-content', 'musas'],
      (current = []) =>
        current.some((item) => item.id === value.id)
          ? current.map((item) => (item.id === value.id ? value : item))
          : [...current, value],
    );
    void refreshPreview();
  };
  const showMutationError = (error: unknown, fallback: string) => {
    setNotice({ tone: 'error', message: errorText(error, fallback) });
    if (error instanceof ApiClientError && error.status === 409) void refresh();
  };
  const canManage = can('STOREFRONT_CONTENT_MANAGE');
  const canPublish = can('STOREFRONT_CONTENT_PUBLISH');
  const canMedia = can('STOREFRONT_MEDIA_MANAGE');
  const selectedHero = heroes.data?.find((item) => item.id === heroId) ?? null;
  const selectedMusa = musas.data?.find((item) => item.id === musaId) ?? null;

  useEffect(() => {
    if (!configuration.data || !categories.data) return;
    setSectionDraft(configuration.data.sections);
    const publicCategories = categories.data
      .filter((category) => category.active && category.publiclyVisible)
      .sort(
        (left, right) =>
          Number(left.parentId !== null) - Number(right.parentId !== null) ||
          left.position - right.position ||
          left.name.localeCompare(right.name),
      );
    const publicIds = new Set(publicCategories.map((category) => category.id));
    const configured = [...configuration.data.featuredCategories]
      .sort((left, right) => left.position - right.position)
      .map((item) => item.categoryId)
      .filter((id) => publicIds.has(id));
    const configuredIds = new Set(configured);
    setFeaturedDraft([
      ...configured,
      ...publicCategories
        .filter((category) => !configuredIds.has(category.id))
        .map((category) => category.id),
    ]);
  }, [configuration.data, categories.data]);

  const saveSections = useMutation({
    mutationFn: (sections: HomeConfigurationAdminResponse['sections']) =>
      api.admin.updateStorefrontHomeSections({
        expectedVersion: configuration.data!.version,
        sections: sections.map(({ id, title, enabled }) => ({ sectionId: id, title, enabled })),
        orderedSectionIds: sections.map((section) => section.id),
      }),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Estrutura da Home atualizada.' });
      syncHomeConfiguration(value);
    },
    onError: (error) => showMutationError(error, 'Não foi possível salvar a estrutura.'),
  });
  const saveCategories = useMutation({
    mutationFn: (categoryIds: string[]) =>
      api.admin.setStorefrontFeaturedCategories({
        expectedHomeVersion: configuration.data!.version,
        categoryIds,
      }),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Ordem das categorias atualizada.' });
      syncHomeConfiguration(value);
    },
    onError: (error) => showMutationError(error, 'Não foi possível salvar as categorias.'),
  });
  const reorderMusa = useMutation({
    mutationFn: (orderedIds: string[]) => api.admin.reorderMusaFit({ orderedIds }),
    onSuccess: () => {
      setNotice({ tone: 'success', message: 'Ordem das Musas atualizada.' });
      void refresh();
    },
    onError: (error) => showMutationError(error, 'Não foi possível alterar a ordem.'),
  });
  const publishHero = useMutation({
    mutationFn: ({ id, request }: { id: string; request: PublicationRequest }) =>
      api.admin.publishHero(id, request),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Publicação do Hero atualizada.' });
      syncHero(value);
    },
    onError: (error) => showMutationError(error, 'A publicação do Hero foi recusada.'),
  });
  const archiveHero = useMutation({
    mutationFn: (item: HeroAdminResponse) =>
      api.admin.archiveHero(item.id, { expectedVersion: item.version }),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Hero arquivado.' });
      syncHero(value);
    },
    onError: (error) => showMutationError(error, 'Não foi possível arquivar o Hero.'),
  });
  const publishMusa = useMutation({
    mutationFn: ({ id, request }: { id: string; request: PublicationRequest }) =>
      api.admin.publishMusaFit(id, request),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Publicação da Musa atualizada.' });
      syncMusa(value);
    },
    onError: (error) => showMutationError(error, 'A publicação da Musa foi recusada.'),
  });
  const archiveMusa = useMutation({
    mutationFn: (item: MusaFitAdminResponse) =>
      api.admin.archiveMusaFit(item.id, { expectedVersion: item.version }),
    onSuccess: (value) => {
      setNotice({ tone: 'success', message: 'Musa arquivada.' });
      syncMusa(value);
    },
    onError: (error) => showMutationError(error, 'Não foi possível arquivar a Musa.'),
  });
	const unarchiveMusa = useMutation({
	  mutationFn: (item: MusaFitAdminResponse) =>
		api.admin.unarchiveMusaFit(item.id, { expectedVersion: item.version }),
	  onSuccess: (value) => {
		setNotice({ tone: 'success', message: 'Musa desarquivada como rascunho.' });
		syncMusa(value);
	  },
	  onError: (error) => showMutationError(error, 'Não foi possível desarquivar a Musa.'),
	});
	const deleteMusa = useMutation({
	  mutationFn: (item: MusaFitAdminResponse) => api.admin.deleteMusaFit(item.id, item.version),
	  onSuccess: (_value, item) => {
		queryClient.setQueryData<MusaFitAdminResponse[]>(
		  ['storefront-content', 'musas'],
		  (current = []) => current.filter((candidate) => candidate.id !== item.id),
		);
		setMusaToDelete(null);
		setMusaId(null);
		setNotice({ tone: 'success', message: 'Musa excluída permanentemente.' });
		void refreshPreview();
	  },
	  onError: (error) => showMutationError(error, 'Não foi possível excluir a Musa.'),
	});
  const upload = useMutation({
    mutationFn: (file: File) => api.admin.uploadStorefrontMedia(file),
    onSuccess: () => {
      setNotice({ tone: 'success', message: 'Imagem enviada para a biblioteca.' });
      void refresh();
    },
    onError: (error) =>
      setNotice({ tone: 'error', message: errorText(error, 'Não foi possível enviar a imagem.') }),
  });
  const removeMedia = useMutation({
    mutationFn: (id: string) => api.admin.deleteStorefrontMedia(id),
    onSuccess: () => {
      setMediaToDelete(null);
      setNotice({ tone: 'success', message: 'Imagem excluída da biblioteca.' });
      void refresh();
    },
    onError: (error) =>
      setNotice({
        tone: 'error',
        message: errorText(error, 'A imagem ainda está em uso ou não pode ser excluída.'),
      }),
  });

  function changeSections(
    change: (
      sections: HomeConfigurationAdminResponse['sections'],
    ) => HomeConfigurationAdminResponse['sections'],
  ) {
    setSectionDraft((current) =>
      change(current).map((section, position) => ({ ...section, position })),
    );
  }
  function moveMusa(id: string, direction: -1 | 1) {
    const items = [...(musas.data ?? [])]
      .filter((item) => item.status !== 'ARCHIVED')
      .sort((a, b) => a.position - b.position);
    const index = items.findIndex((item) => item.id === id);
    const target = index + direction;
    if (target < 0 || target >= items.length) return;
    const current = items[index];
    const destination = items[target];
    if (!current || !destination) return;
    [items[index], items[target]] = [destination, current];
    reorderMusa.mutate(items.map((item) => item.id));
  }
  const categoryById = useMemo(
    () => new Map(categories.data?.map((item) => [item.id, item]) ?? []),
    [categories.data],
  );

  if (configuration.isLoading || heroes.isLoading || musas.isLoading || media.isLoading)
    return <LoadingState label="Carregando conteúdo da loja" />;
  if (configuration.error || heroes.error || musas.error || media.error)
    return (
      <QueryError
        error={(configuration.error ?? heroes.error ?? musas.error ?? media.error)!}
        retry={() => void refresh()}
      />
    );

  return (
    <section className="sf-storefront-page">
      <header className="sf-page-header">
        <div>
          <span className="sf-eyebrow">Conteúdo da loja · Página inicial</span>
          <h1>Conteúdo da Loja</h1>
          <p>
            Organize a página inicial da loja, escolha o banner principal, a ordem das categorias,
            os lançamentos e as Musas.
          </p>
        </div>
        <Button variant="secondary" onClick={() => void preview.refetch()}>
          Atualizar visualização
        </Button>
      </header>
      {!canManage && (
        <p className="sf-storefront-readonly" role="status">
          Você possui acesso de leitura. As ações de edição permanecem desabilitadas.
        </p>
      )}
      <nav className="sf-storefront-tabs" aria-label="Áreas de conteúdo">
        {(
          [
            ['home', 'Home'],
            ['hero', 'Hero'],
            ['musas', 'Musas'],
            ['categories', 'Categorias'],
            ['media', 'Imagens'],
          ] as const
        ).map(([panel, label]) => (
          <a
            key={panel}
            href={`#storefront-${panel}`}
            className={activePanel === panel ? 'active' : ''}
            aria-current={activePanel === panel ? 'page' : undefined}
            onClick={() => setActivePanel(panel)}
          >
            {label}
          </a>
        ))}
      </nav>
      <div className="sf-storefront-grid">
        <div className="sf-storefront-main">
          <article id="storefront-home" className="sf-storefront-card">
            <header>
              <div>
                <span className="sf-eyebrow">Composição</span>
                <h2>Seções da Home</h2>
              </div>
              <Button
                busy={saveSections.isPending}
                disabled={!canManage || saveCategories.isPending}
                onClick={() => saveSections.mutate(sectionDraft)}
              >
                Salvar estrutura
              </Button>
            </header>
            <ol className="sf-storefront-sortable">
              {sectionDraft.map((section, index, all) => (
                <li key={section.id}>
                  <div>
                    <strong>{sectionNames[section.type]}</strong>
                    <input
                      aria-label={`Título de ${sectionNames[section.type]}`}
                      value={section.title ?? ''}
                      placeholder="Título opcional"
                      disabled={!canManage}
                      onChange={(event) =>
                        changeSections((sections) =>
                          sections.map((item) =>
                            item.id === section.id
                              ? { ...item, title: event.target.value || null }
                              : item,
                          ),
                        )
                      }
                    />
                  </div>
                  <label className="sf-storefront-toggle">
                    <input
                      type="checkbox"
                      checked={section.enabled}
                      disabled={!canManage}
                      onChange={() =>
                        changeSections((sections) =>
                          sections.map((item) =>
                            item.id === section.id ? { ...item, enabled: !item.enabled } : item,
                          ),
                        )
                      }
                    />
                    Ativa
                  </label>
                  <div className="sf-storefront-order">
                    <button
                      disabled={!canManage || index === 0}
                      onClick={() =>
                        changeSections((sections) => {
                          const next = [...sections];
                          const previous = next[index - 1];
                          const current = next[index];
                          if (!previous || !current) return sections;
                          next[index - 1] = current;
                          next[index] = previous;
                          return next;
                        })
                      }
                      aria-label={`Mover ${sectionNames[section.type]} para cima`}
                    >
                      ↑
                    </button>
                    <button
                      disabled={!canManage || index === all.length - 1}
                      onClick={() =>
                        changeSections((sections) => {
                          const next = [...sections];
                          const current = next[index];
                          const following = next[index + 1];
                          if (!current || !following) return sections;
                          next[index] = following;
                          next[index + 1] = current;
                          return next;
                        })
                      }
                      aria-label={`Mover ${sectionNames[section.type]} para baixo`}
                    >
                      ↓
                    </button>
                  </div>
                </li>
              ))}
            </ol>
          </article>

          <article id="storefront-hero" className="sf-storefront-card">
            <header>
              <div>
                <span className="sf-eyebrow">Editorial visual</span>
                <h2>Hero</h2>
              </div>
              {canManage && (
                <Button variant="secondary" onClick={() => setHeroId('new')}>
                  Novo Hero
                </Button>
              )}
            </header>
            <div className="sf-storefront-list">
              {heroes.data?.map((item) => (
                <button
                  key={item.id}
                  className={heroId === item.id ? 'is-selected' : ''}
                  onClick={() => setHeroId(item.id)}
                >
                  <span>
                    <strong>{item.internalName}</strong>
                    <small>{item.title}</small>
                  </span>
                  <StatusBadge tone={statusTone(item.status)}>
                    {statusNames[item.status]}
                  </StatusBadge>
                </button>
              ))}
            </div>
            {!heroes.data?.length && (
              <EmptyState
                title="Nenhum Hero cadastrado"
                description="Crie uma peça editorial para iniciar a Home."
              />
            )}
            {(selectedHero || heroId === 'new') && (
              <HeroEditor
                key={selectedHero?.id ?? 'new'}
                item={selectedHero}
                media={media.data ?? []}
                categories={categories.data ?? []}
                products={products.data?.content ?? []}
                canManage={canManage}
                canPublish={canPublish}
                publicationPending={publishHero.isPending || archiveHero.isPending}
                onClose={() => setHeroId(null)}
                onSaved={() => {
                  setHeroId(null);
                  void refresh();
                }}
                onNotice={setNotice}
                onPublish={(item, request) => publishHero.mutate({ id: item.id, request })}
                onArchive={(item) => archiveHero.mutate(item)}
              />
            )}
          </article>

          <article id="storefront-musas" className="sf-storefront-card">
            <header>
              <div>
                <span className="sf-eyebrow">Comunidade & inspiração</span>
                <h2>Musas OUSE FLOW</h2>
              </div>
              {canManage && (
                <Button variant="secondary" onClick={() => setMusaId('new')}>
                  Nova Musa
                </Button>
              )}
            </header>
            <p>
              A primeira musa publicada aparece em destaque. Use as setas para organizar as demais.
            </p>
            {!musas.data?.some((item) => item.status !== 'ARCHIVED') && (
              <EmptyState
                title="Sua comunidade começa aqui"
                description="Adicione uma foto, conte a história da musa e conecte o look ao catálogo."
              />
            )}
            <div className="sf-storefront-list">
              {[...(musas.data ?? [])]
                .filter((item) => item.status !== 'ARCHIVED')
                .sort((a, b) => a.position - b.position)
                .map((item, index, all) => (
                  <div key={item.id} className="sf-storefront-list-row">
                    <button
                      className={musaId === item.id ? 'is-selected' : ''}
                      onClick={() => setMusaId(item.id)}
                    >
                      <img
                        className="sf-musa-list-image"
                        src={api.admin.storefrontMediaContentUrl(item.desktopMediaId)}
                        alt=""
                      />
                      <span>
                        <strong>{item.name}</strong>
                        <small>{item.subtitle ?? 'Sem subtítulo'}</small>
                      </span>
                      <StatusBadge tone={statusTone(item.status)}>
                        {statusNames[item.status]}
                      </StatusBadge>
                    </button>
                    <span className="sf-storefront-order">
                      <button
                        disabled={!canManage || reorderMusa.isPending || index === 0}
                        onClick={() => moveMusa(item.id, -1)}
                        aria-label={`Mover ${item.name} para cima`}
                      >
                        ↑
                      </button>
                      <button
                        disabled={!canManage || reorderMusa.isPending || index === all.length - 1}
                        onClick={() => moveMusa(item.id, 1)}
                        aria-label={`Mover ${item.name} para baixo`}
                      >
                        ↓
                      </button>
                    </span>
                  </div>
                ))}
            </div>
            {musas.data?.some((item) => item.status === 'ARCHIVED') && (
              <details className="sf-musa-options">
                <summary>Musas arquivadas</summary>
                <div className="sf-storefront-list">
                  {musas.data
                    .filter((item) => item.status === 'ARCHIVED')
                    .map((item) => (
                      <div key={item.id} className="sf-storefront-list-row">
                        <button
                          className={musaId === item.id ? 'is-selected' : ''}
                          onClick={() => setMusaId(item.id)}
                        >
                          <img
                            className="sf-musa-list-image"
                            src={api.admin.storefrontMediaContentUrl(item.desktopMediaId)}
                            alt=""
                          />
                          <span>
                            <strong>{item.name}</strong>
                            <small>Disponível para consulta</small>
                          </span>
                          <StatusBadge tone={statusTone(item.status)}>
                            {statusNames[item.status]}
                          </StatusBadge>
                        </button>
                      </div>
                    ))}
                </div>
              </details>
            )}
            {(selectedMusa || musaId === 'new') && (
              <MusaEditor
                key={selectedMusa?.id ?? 'new'}
                nextPosition={Math.max(-1, ...(musas.data ?? []).map((musa) => musa.position)) + 1}
                canMedia={canMedia}
                item={selectedMusa}
                media={media.data ?? []}
                categories={categories.data ?? []}
                products={products.data?.content ?? []}
                canManage={canManage}
                canPublish={canPublish}
				publicationPending={
				  publishMusa.isPending ||
				  archiveMusa.isPending ||
				  unarchiveMusa.isPending ||
				  deleteMusa.isPending
				}
                onClose={() => setMusaId(null)}
                onSaved={(value) => {
                  syncMusa(value);
                  setMusaId(value.id);
                }}
                onConflict={() => void refresh()}
                onMediaUploaded={() =>
                  void queryClient.invalidateQueries({ queryKey: ['storefront-content', 'media'] })
                }
                onNotice={setNotice}
                onPublish={(item, request) => publishMusa.mutate({ id: item.id, request })}
                onArchive={(item) => archiveMusa.mutate(item)}
				onUnarchive={(item) => unarchiveMusa.mutate(item)}
				onDelete={setMusaToDelete}
              />
            )}
          </article>

          <article id="storefront-categories" className="sf-storefront-card">
            <header>
              <div>
                <span className="sf-eyebrow">Navegação editorial</span>
                <h2>Ordem das categorias</h2>
              </div>
              <Button
                busy={saveCategories.isPending}
                disabled={!canManage || saveSections.isPending}
                onClick={() => saveCategories.mutate(featuredDraft)}
              >
                Salvar ordem
              </Button>
            </header>
            <p>
              Todas as categorias públicas aparecem automaticamente na loja. Defina apenas a ordem;
              categorias-pai entram primeiro por padrão.
            </p>
            <ol className="sf-storefront-selected-categories">
              {featuredDraft.map((id, index) => (
                <li key={id}>
                  <span>
                    {categoryById.get(id)?.name ?? 'Categoria removida'}
                    {categoryById.get(id)?.parentId === null && (
                      <small className="sf-storefront-category-kind">Categoria-pai</small>
                    )}
                  </span>
                  <span className="sf-storefront-order">
                    <button
                      disabled={!canManage || index === 0}
                      onClick={() =>
                        setFeaturedDraft((current) => {
                          const next = [...current];
                          const previous = next[index - 1];
                          const selected = next[index];
                          if (!previous || !selected) return current;
                          next[index - 1] = selected;
                          next[index] = previous;
                          return next;
                        })
                      }
                      aria-label="Mover categoria para cima"
                    >
                      ↑
                    </button>
                    <button
                      disabled={!canManage || index === featuredDraft.length - 1}
                      onClick={() =>
                        setFeaturedDraft((current) => {
                          const next = [...current];
                          const selected = next[index];
                          const following = next[index + 1];
                          if (!selected || !following) return current;
                          next[index] = following;
                          next[index + 1] = selected;
                          return next;
                        })
                      }
                      aria-label="Mover categoria para baixo"
                    >
                      ↓
                    </button>
                  </span>
                </li>
              ))}
            </ol>
          </article>

          <article id="storefront-media" className="sf-storefront-card">
            <header>
              <div>
                <span className="sf-eyebrow">Biblioteca</span>
                <h2>Imagens de campanha</h2>
              </div>
              {canMedia && (
                <label className="sf-button sf-button--secondary">
                  Enviar imagem
                  <input
                    className="sr-only"
                    type="file"
                    accept="image/jpeg,image/png"
                    onChange={(event) => {
                      const file = event.target.files?.[0];
                      if (file) upload.mutate(file);
                      event.currentTarget.value = '';
                    }}
                  />
                </label>
              )}
            </header>
            <div className="sf-storefront-media">
              {media.data?.map((item) => (
                <figure key={item.id}>
                  <img src={api.admin.storefrontMediaContentUrl(item.id)} alt="" />
                  <figcaption>
                    {item.originalFileName ?? 'Imagem'}
                    <small>
                      {item.width}×{item.height}
                    </small>
                    {canMedia && (
                      <button
                        disabled={removeMedia.isPending}
                        onClick={() => setMediaToDelete(item.id)}
                      >
                        Excluir
                      </button>
                    )}
                  </figcaption>
                </figure>
              ))}
            </div>
            {!media.data?.length && (
              <EmptyState
                title="Biblioteca vazia"
                description="Envie imagens JPEG ou PNG antes de criar uma peça editorial."
              />
            )}
            {mediaToDelete && (
              <div
                className="sf-storefront-confirm"
                role="alertdialog"
                aria-label="Confirmar exclusão"
              >
                <p>
                  Excluir esta imagem? Ela só será removida se não estiver vinculada a conteúdo
                  publicado.
                </p>
                <Button
                  variant="danger"
                  busy={removeMedia.isPending}
                  onClick={() => removeMedia.mutate(mediaToDelete)}
                >
                  Excluir imagem
                </Button>
                <Button variant="secondary" onClick={() => setMediaToDelete(null)}>
                  Cancelar
                </Button>
              </div>
            )}
          </article>
        </div>
        <HomePreview
          value={preview.data}
          loading={preview.isLoading}
          at={previewAt}
          onAtChange={setPreviewAt}
        />
      </div>
      {notice && (
        <Toast tone={notice.tone} message={notice.message} onClose={() => setNotice(null)} />
      )}
	  <Modal
		open={Boolean(musaToDelete)}
		title="Excluir Musa"
		onClose={() => !deleteMusa.isPending && setMusaToDelete(null)}
		actions={
		  <>
			<Button
			  variant="secondary"
			  disabled={deleteMusa.isPending}
			  onClick={() => setMusaToDelete(null)}
			>
			  Cancelar
			</Button>
			<Button
			  variant="danger"
			  busy={deleteMusa.isPending}
			  onClick={() => musaToDelete && deleteMusa.mutate(musaToDelete)}
			>
			  Excluir permanentemente
			</Button>
		  </>
		}
	  >
		<p>
		  Esta ação exclui a Musa permanentemente. A imagem permanece na biblioteca para
		  reutilização.
		</p>
	  </Modal>
    </section>
  );
}

function HeroEditor({
  item,
  media,
  categories,
  products,
  canManage,
  canPublish,
  publicationPending,
  onClose,
  onSaved,
  onNotice,
  onPublish,
  onArchive,
}: {
  item: HeroAdminResponse | null;
  media: StorefrontMediaAdminResponse[];
  categories: Array<{ id: string; name: string; active: boolean }>;
  products: Array<{ id: string; name: string; active: boolean }>;
  canManage: boolean;
  canPublish: boolean;
  publicationPending: boolean;
  onClose: () => void;
  onSaved: () => void;
  onNotice: (notice: Notice) => void;
  onPublish: (item: HeroAdminResponse, request: PublicationRequest) => void;
  onArchive: (item: HeroAdminResponse) => void;
}) {
  const [form, setForm] = useState(() => ({
    internalName: item?.internalName ?? '',
    eyebrow: item?.eyebrow ?? '',
    title: item?.title ?? '',
    description: item?.description ?? '',
    desktopMediaId: item?.desktopMediaId ?? '',
    mobileMediaId: item?.mobileMediaId ?? '',
    imageAlt: item?.imageAlt ?? '',
    decorativeImage: item?.decorativeImage ?? false,
    focalX: item?.focalPoint.x ?? 50,
    focalY: item?.focalPoint.y ?? 50,
    link: (item?.link ?? {
      type: 'NONE' as const,
      targetId: null,
      internalPath: null,
      ctaLabel: null,
    }) as ContentLinkRequest,
    priority: item?.priority ?? 0,
  }));
  const mutation = useMutation({
    mutationFn: () => {
      const { focalX, focalY, ...draft } = form;
      const body = {
        ...draft,
        eyebrow: form.eyebrow || null,
        description: form.description || null,
        desktopMediaId: form.desktopMediaId,
        mobileMediaId: form.mobileMediaId || null,
        imageAlt: form.imageAlt || null,
        focalPoint: { x: Number(focalX), y: Number(focalY) },
      };
      return item
        ? api.admin.updateHero(item.id, { ...body, expectedVersion: item.version })
        : api.admin.createHero(body);
    },
    onSuccess: () => {
      onNotice({ tone: 'success', message: item ? 'Hero salvo.' : 'Hero criado como rascunho.' });
      onSaved();
    },
    onError: (error) =>
      onNotice({ tone: 'error', message: errorText(error, 'Não foi possível salvar o Hero.') }),
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) =>
    setForm((current) => ({ ...current, [key]: value }));
  return (
    <form
      className="sf-storefront-editor"
      onSubmit={(event: FormEvent) => {
        event.preventDefault();
        mutation.mutate();
      }}
    >
      <div className="sf-storefront-editor-intro">
        <div>
          <span className="sf-eyebrow">Banner principal da loja</span>
          <h3>{item ? `Editar ${item.internalName}` : 'Criar Hero'}</h3>
        </div>
        <p>Preencha o texto, escolha as imagens e defina para onde o botão levará a cliente.</p>
      </div>
      <div className="sf-storefront-fields">
        <Field
          label="Nome da campanha *"
          help="Usado somente no painel para você identificar este Hero. Não aparece para a cliente."
        >
          <input
            required
            disabled={!canManage}
            value={form.internalName}
            onChange={(event) => set('internalName', event.target.value)}
            placeholder="Ex.: Coleção Primavera"
          />
        </Field>
        <Field
          label="Chamada curta"
          help="Texto pequeno exibido acima do título. Use para destacar uma coleção ou novidade."
        >
          <input
            disabled={!canManage}
            value={form.eyebrow}
            onChange={(event) => set('eyebrow', event.target.value)}
            placeholder="Ex.: Nova coleção"
            maxLength={60}
          />
        </Field>
        <Field
          label="Título principal *"
          help="Mensagem de maior destaque no Hero. Prefira uma frase curta, com até três linhas."
        >
          <input
            required
            disabled={!canManage}
            value={form.title}
            onChange={(event) => set('title', event.target.value)}
            placeholder="Ex.: Seu treino começa no look."
            maxLength={160}
          />
        </Field>
        <div className="sf-storefront-wide">
          <Field
            label="Texto de apoio"
            help="Complementa o título com uma explicação breve. É opcional e aparece sobre o Hero."
          >
            <textarea
              disabled={!canManage}
              value={form.description}
              onChange={(event) => set('description', event.target.value)}
              placeholder="Conte em uma ou duas frases o destaque desta campanha."
              maxLength={500}
            />
          </Field>
        </div>
        <MediaSelect
          required
          label="Imagem para computador *"
          help="Imagem horizontal usada em telas grandes. Deixe a área do texto mais limpa e mantenha a modelo longe das bordas."
          recommendation="Recomendado: 1920 × 900 px · JPEG ou PNG · até 8 MB"
          value={form.desktopMediaId}
          media={media}
          onChange={(value) => set('desktopMediaId', value ?? '')}
        />
        <MediaSelect
          label="Imagem para celular"
          help="Imagem vertical opcional para evitar cortes ruins no celular. Sem ela, o sistema recorta a imagem de computador."
          recommendation="Recomendado: 1080 × 1350 px (4:5) · JPEG ou PNG · até 8 MB"
          value={form.mobileMediaId}
          media={media}
          onChange={(value) => set('mobileMediaId', value ?? '')}
        />
        <Field
          label="Descrição da imagem para acessibilidade"
          help="Descreva objetivamente a modelo, a roupa e a cena para pessoas que usam leitor de tela."
        >
          <input
            disabled={!canManage || form.decorativeImage}
            required={!form.decorativeImage}
            value={form.imageAlt}
            onChange={(event) => set('imageAlt', event.target.value)}
            placeholder="Ex.: Mulher usando conjunto azul-marinho em estúdio claro"
            maxLength={180}
          />
        </Field>
        <Field
          label="Tipo da imagem"
          help="Marque como decorativa somente quando a imagem não acrescentar informação importante além dos textos do Hero."
        >
          <span className="sf-storefront-check">
            <input
              type="checkbox"
              disabled={!canManage}
              checked={form.decorativeImage}
              onChange={(event) => {
                set('decorativeImage', event.target.checked);
                if (event.target.checked) set('imageAlt', '');
              }}
            />
            A imagem é apenas decorativa
          </span>
        </Field>
      </div>
      <ContentLinkFields
        value={form.link}
        onChange={(value) => set('link', value)}
        categories={categories}
        products={products}
      />
      <div className="sf-storefront-editor-actions">
        <Button busy={mutation.isPending} disabled={!canManage} type="submit">
          Salvar rascunho
        </Button>
        <Button variant="secondary" type="button" onClick={onClose}>
          Fechar
        </Button>
      </div>
      {item && (
        <PublicationControls
          item={item}
          kind="Hero"
          disabled={!canPublish || mutation.isPending || publicationPending}
          onPublish={(request) => onPublish(item, request)}
          onArchive={() => onArchive(item)}
        />
      )}
    </form>
  );
}

function HomePreview({
  value,
  loading,
  at,
  onAtChange,
}: {
  value: StorefrontHomeResponse | undefined;
  loading: boolean;
  at: string;
  onAtChange: (value: string) => void;
}) {
  const [device, setDevice] = useState<'desktop' | 'mobile'>('desktop');
  function renderSection(section: StorefrontHomeResponse['sections'][number]) {
    if (section.type === 'HERO') {
      const hero = section.payload.hero;
      return (
        <>
          {hero ? (
            <>
              <img
                src={
                  device === 'mobile'
                    ? (hero.mobileImageUrl ?? hero.desktopImageUrl)
                    : hero.desktopImageUrl
                }
                alt={hero.decorativeImage ? '' : (hero.imageAlt ?? '')}
              />
              <strong>{hero.title}</strong>
              <p>{hero.description}</p>
              {hero.cta && <button>{hero.cta.label}</button>}
            </>
          ) : (
            <p>Sem Hero publicado</p>
          )}
        </>
      );
    }
    if (section.type === 'FEATURED_CATEGORIES')
      return (
        <>
          <h3>{section.title ?? 'Explore por categoria'}</h3>
          <div>
            {section.payload.categories.map((category) => (
              <span key={category.id}>{category.name}</span>
            ))}
          </div>
        </>
      );
    if (section.type === 'NEW_ARRIVALS')
      return (
        <>
          <h3>{section.payload.newArrivals.title}</h3>
          <p>
            {section.payload.newArrivals.products.length} produtos para{' '}
            {selectionWindowNames[section.payload.newArrivals.selectionWindow] ??
              section.payload.newArrivals.selectionWindow}
          </p>
        </>
      );
    return (
      <>
        <h3>{section.title ?? 'Musas OUSE FLOW'}</h3>
        {section.payload.features.map((feature) => (
          <div key={feature.name}>
            <img
              src={
                device === 'mobile'
                  ? (feature.mobileImageUrl ?? feature.desktopImageUrl)
                  : feature.desktopImageUrl
              }
              alt={feature.decorativeImage ? '' : (feature.imageAlt ?? '')}
            />
            <strong>{feature.name}</strong>
          </div>
        ))}
      </>
    );
  }
  return (
    <aside className="sf-storefront-preview">
      <header>
        <span className="sf-eyebrow">Visualização da loja</span>
        <h2>Página inicial</h2>
        <div className="sf-storefront-devices" aria-label="Tamanho da visualização">
          <button
            className={device === 'desktop' ? 'active' : ''}
            onClick={() => setDevice('desktop')}
            aria-pressed={device === 'desktop'}
          >
            Computador
          </button>
          <button
            className={device === 'mobile' ? 'active' : ''}
            onClick={() => setDevice('mobile')}
            aria-pressed={device === 'mobile'}
          >
            Celular 390 px
          </button>
        </div>
        <label>
          Visualizar na data e hora
          <input
            type="datetime-local"
            value={at}
            onChange={(event) => onAtChange(event.target.value)}
          />
        </label>
      </header>
      {loading ? (
        <LoadingState label="Montando a visualização" />
      ) : !value ? (
        <EmptyState
          title="Visualização indisponível"
          description="Atualize para consultar a composição atual."
        />
      ) : (
        <>
          <div className={`sf-storefront-preview-canvas is-${device}`}>
            {value.sections.map((section) => (
              <section
                key={`${section.type}-${section.position}`}
                className={`sf-storefront-preview-${section.type.toLowerCase()}`}
              >
                <small>{sectionNames[section.type]}</small>
                {renderSection(section)}
              </section>
            ))}
          </div>
          {value.warnings.length > 0 && (
            <div className="sf-storefront-warnings" role="alert">
              <strong>Atenção antes de publicar</strong>
              {value.warnings.map((warning) => (
                <p key={`${warning.code}-${warning.resourceId}`}>
                  {previewWarningText(warning.code, warning.message)}
                </p>
              ))}
            </div>
          )}
        </>
      )}
    </aside>
  );
}
