import { ApiClientError } from '@space-fit/api-client';
import type {
  MusaFitAdminResponse,
  PublicationRequest,
  StorefrontMediaAdminResponse,
} from '@space-fit/contracts';
import { Button, Field } from '@space-fit/ui';
import { useMutation } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';

import { api } from '../../app/providers/api';
import { ContentLinkFields, MediaSelect, PublicationControls } from './ContentFields';
import { errorText, type Notice } from './content-helpers';
import { createMusaForm, toMusaDraft, type MusaForm } from './musa-form';

type MusaEditorProps = {
  item: MusaFitAdminResponse | null;
  nextPosition: number;
  media: StorefrontMediaAdminResponse[];
  categories: Array<{ id: string; name: string; active: boolean }>;
  products: Array<{ id: string; name: string; active: boolean }>;
  canManage: boolean;
  canPublish: boolean;
  canMedia: boolean;
  publicationPending: boolean;
  onClose: () => void;
  onSaved: (item: MusaFitAdminResponse) => void;
  onNotice: (notice: Notice) => void;
  onConflict: () => void;
  onMediaUploaded: () => void;
  onPublish: (item: MusaFitAdminResponse, request: PublicationRequest) => void;
  onArchive: (item: MusaFitAdminResponse) => void;
	onUnarchive: (item: MusaFitAdminResponse) => void;
	onDelete: (item: MusaFitAdminResponse) => void;
};

export function MusaEditor({
  item,
  nextPosition,
  media,
  categories,
  products,
  canManage,
  canPublish,
  canMedia,
  publicationPending,
  onClose,
  onSaved,
  onNotice,
  onConflict,
  onMediaUploaded,
  onPublish,
  onArchive,
	onUnarchive,
	onDelete,
}: MusaEditorProps) {
  const [form, setForm] = useState(() => createMusaForm(item, nextPosition));
  const [savedDraft, setSavedDraft] = useState(() =>
    JSON.stringify(toMusaDraft(createMusaForm(item, nextPosition))),
  );
  const [uploaded, setUploaded] = useState<StorefrontMediaAdminResponse | null>(null);
  const editable = canManage && item?.status !== 'ARCHIVED';
  const draft = toMusaDraft(form);
  const dirty = JSON.stringify(draft) !== savedDraft;
  const set = <K extends keyof MusaForm>(key: K, value: MusaForm[K]) =>
    setForm((current) => ({ ...current, [key]: value }));

  const save = useMutation({
    mutationFn: () =>
      item
        ? api.admin.updateMusaFit(item.id, {
            ...draft,
            position: item.position,
            expectedVersion: item.version,
          })
        : api.admin.createMusaFit(draft),
    onSuccess: (value) => {
      const current = createMusaForm(value);
      setForm(current);
      setSavedDraft(JSON.stringify(toMusaDraft(current)));
      onNotice({
        tone: 'success',
        message: item ? 'Musa salva.' : 'Musa criada. Publique quando estiver pronta.',
      });
      onSaved(value);
    },
    onError: (error) => {
      onNotice({ tone: 'error', message: errorText(error, 'Não foi possível salvar a musa.') });
      if (error instanceof ApiClientError && error.status === 409) onConflict();
    },
  });
  const upload = useMutation({
    mutationFn: (file: File) => api.admin.uploadStorefrontMedia(file),
    onSuccess: (value) => {
      setUploaded(value);
      set('desktopMediaId', value.id);
      onMediaUploaded();
    },
    onError: (error) =>
      onNotice({ tone: 'error', message: errorText(error, 'Não foi possível enviar a foto.') }),
  });
  const images =
    uploaded && !media.some((image) => image.id === uploaded.id) ? [uploaded, ...media] : media;
  const busy = save.isPending || upload.isPending || publicationPending;

  function submit(event: FormEvent) {
    event.preventDefault();
    if (editable && !busy) save.mutate();
  }

  return (
    <form className="sf-storefront-editor sf-musa-editor" onSubmit={submit}>
      <header className="sf-storefront-editor-intro">
        <div>
          <span className="sf-eyebrow">Comunidade</span>
          <h3>{item ? `Editar ${item.name}` : 'Nova musa'}</h3>
        </div>
        <p>
          Escolha a foto, conte a história e conecte o look. A primeira musa publicada será o
          destaque da home.
        </p>
      </header>
      <fieldset className="sf-musa-form-body" disabled={!editable || busy}>
        <div className="sf-musa-editor-grid">
          <div className="sf-musa-photo-field">
            <div className="sf-musa-photo-preview">
              {form.desktopMediaId ? (
                <img
                  src={api.admin.storefrontMediaContentUrl(form.desktopMediaId)}
                  alt="Prévia do enquadramento"
                  style={{ objectPosition: `${form.focalPoint.x}% ${form.focalPoint.y}%` }}
                />
              ) : (
                <span>Sua foto aparece aqui</span>
              )}
            </div>
            <MediaSelect
              required
              label="Foto da musa"
              help="Escolha da biblioteca ou envie uma nova foto."
              recommendation="JPEG ou PNG · até 8 MB · sugerido: 1600 × 2000 px"
              value={form.desktopMediaId}
              media={images}
              onChange={(value) => set('desktopMediaId', value ?? '')}
            />
            {canMedia && (
              <label className="sf-musa-upload">
                Enviar nova foto
                <input
                  type="file"
                  accept="image/jpeg,image/png"
                  disabled={busy || !editable}
                  onChange={(event) => {
                    const file = event.target.files?.[0];
                    event.currentTarget.value = '';
                    if (!file) return;
                    if (file.size > 8 * 1024 * 1024) {
                      onNotice({ tone: 'error', message: 'Escolha uma foto com até 8 MB.' });
                      return;
                    }
                    if (!['image/jpeg', 'image/png'].includes(file.type)) {
                      onNotice({ tone: 'error', message: 'Use uma foto JPEG ou PNG.' });
                      return;
                    }
                    upload.mutate(file);
                  }}
                />
              </label>
            )}
            {upload.isPending && <p role="status">Enviando foto…</p>}
          </div>
          <div className="sf-musa-story-fields">
            <Field label="Nome da musa">
              <input
                required
                maxLength={120}
                value={form.name}
                placeholder="Como ela será apresentada"
                onChange={(event) => set('name', event.target.value)}
              />
            </Field>
            <Field label="Sobre ela (opcional)" help="Cidade, modalidade ou uma descrição curta.">
              <input
                maxLength={160}
                value={form.subtitle}
                placeholder="São Paulo · Pilates"
                onChange={(event) => set('subtitle', event.target.value)}
              />
            </Field>
            <Field
              label="Depoimento (opcional)"
              help="Exibido quando a musa for o destaque principal."
            >
              <textarea
                maxLength={600}
                rows={4}
                value={form.quote}
                placeholder="O que ela conta sobre treinar com OUSE FLOW?"
                onChange={(event) => set('quote', event.target.value)}
              />
            </Field>
            <ContentLinkFields
              kind="Musa"
              value={form.link}
              onChange={(value) => set('link', value)}
              categories={categories}
              products={products}
            />
          </div>
        </div>
        <details className="sf-musa-options">
          <summary>Ajustar imagem e acessibilidade</summary>
          <div className="sf-storefront-fields">
            <MediaSelect
              label="Foto para celular (opcional)"
              help="Sem outra foto, usamos a principal."
              recommendation="Sugerido: 1080 × 1350 px"
              value={form.mobileMediaId}
              media={images}
              onChange={(value) => set('mobileMediaId', value ?? '')}
            />
            <Field
              label="Descrição da foto"
              help="Ajuda quem usa leitor de tela. Por padrão, usamos o nome da musa."
            >
              <input
                maxLength={180}
                disabled={form.decorativeImage}
                value={form.imageAlt}
                onChange={(event) => set('imageAlt', event.target.value)}
              />
            </Field>
            <Field label="Enquadramento horizontal">
              <input
                type="range"
                min="0"
                max="100"
                value={form.focalPoint.x}
                onChange={(event) =>
                  set('focalPoint', { ...form.focalPoint, x: Number(event.target.value) })
                }
              />
            </Field>
            <Field label="Enquadramento vertical">
              <input
                type="range"
                min="0"
                max="100"
                value={form.focalPoint.y}
                onChange={(event) =>
                  set('focalPoint', { ...form.focalPoint, y: Number(event.target.value) })
                }
              />
            </Field>
          </div>
          <label className="sf-storefront-check">
            <input
              type="checkbox"
              checked={form.decorativeImage}
              onChange={(event) => set('decorativeImage', event.target.checked)}
            />
            Foto apenas decorativa
          </label>
        </details>
      </fieldset>
      <div className="sf-storefront-editor-actions">
        {editable && (
          <Button type="submit" busy={save.isPending} disabled={busy}>
            {item ? 'Salvar alterações' : 'Salvar musa'}
          </Button>
        )}
		{item && item.status !== 'PUBLISHED' && canManage && (
		  <Button variant="danger" type="button" disabled={busy} onClick={() => onDelete(item)}>
			Excluir musa
		  </Button>
		)}
        <Button variant="secondary" type="button" disabled={busy} onClick={onClose}>
          Fechar
        </Button>
        {dirty && <small>Alterações ainda não salvas</small>}
      </div>
      {item && (
        <PublicationControls
          item={item}
          kind="Musa"
          disabled={!canPublish || busy || dirty}
          onPublish={(request) => onPublish(item, request)}
          onArchive={() => onArchive(item)}
		  onUnarchive={() => onUnarchive(item)}
        />
      )}
    </form>
  );
}
