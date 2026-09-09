import { ApiClientError } from '@space-fit/api-client';
import type { AdminCategoryResponse } from '@space-fit/contracts';
import { Button, Field, Modal } from '@space-fit/ui';
import { useEffect, useState, type FormEvent } from 'react';

export interface CategoryFormValues {
  name: string;
  description: string;
  parentId: string;
  imageUrl: string;
  imageAlt: string;
  imageFile: File | null;
}
interface CategoryFormModalProps {
  open: boolean;
  category: AdminCategoryResponse | null;
  initialParentId: string;
  categories: AdminCategoryResponse[];
  saving: boolean;
  error: Error | null;
  onClose: () => void;
  onSubmit: (values: CategoryFormValues) => void;
  canUploadImage: boolean;
}

const emptyValues: CategoryFormValues = { name: '', description: '', parentId: '', imageUrl: '', imageAlt: '', imageFile: null };

function serverFieldError(error: Error | null, field: string) {
  return error instanceof ApiClientError
    ? error.response?.fieldErrors.find((item) => item.field === field)?.message
    : undefined;
}

function categoryRequestError(error: Error | null) {
  if (!(error instanceof ApiClientError)) {
    return error ? 'Não foi possível conectar ao servidor. Seus dados foram preservados.' : null;
  }
  const message = error.response?.message;
  if (message?.includes('same name already exists')) {
    return 'Já existe uma categoria com esse nome no mesmo nível.';
  }
  return message ?? 'Não foi possível salvar a categoria. Seus dados foram preservados.';
}

export function CategoryFormModal({
  open,
  category,
  initialParentId,
  categories,
  saving,
  error,
  onClose,
  onSubmit,
  canUploadImage,
}: CategoryFormModalProps) {
  const [values, setValues] = useState(emptyValues);
  const [nameError, setNameError] = useState<string>();
  const [imagePreview, setImagePreview] = useState('');

  useEffect(() => {
    if (!open) return;
    setValues(category
      ? { name: category.name, description: category.description ?? '', parentId: category.parentId ?? '', imageUrl: category.imageUrl ?? '', imageAlt: category.imageAlt ?? '', imageFile: null }
      : { ...emptyValues, parentId: initialParentId });
    setNameError(undefined);
  }, [category, initialParentId, open]);

  useEffect(() => {
    if (!values.imageFile) {
      setImagePreview(values.imageUrl);
      return;
    }
    const objectUrl = URL.createObjectURL(values.imageFile);
    setImagePreview(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [values.imageFile, values.imageUrl]);

  function submit(event: FormEvent) {
    event.preventDefault();
    const name = values.name.trim();
    if (!name) {
      setNameError('Informe o nome da categoria.');
      return;
    }
    setNameError(undefined);
    if ((values.imageFile || values.imageUrl) && !values.imageAlt.trim()) return;
    onSubmit({ ...values, name, description: values.description.trim(), imageAlt: values.imageAlt.trim() });
  }

  const requestError = categoryRequestError(error);

  return (
    <Modal
      open={open}
      title={category ? 'Editar categoria' : values.parentId ? 'Nova subcategoria' : 'Nova categoria'}
      onClose={() => { if (!saving) onClose(); }}
      actions={(
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" form="category-form" busy={saving}>
            {category ? 'Salvar alterações' : 'Criar categoria'}
          </Button>
        </>
      )}
    >
      <form id="category-form" className="sf-modal-form" onSubmit={submit} noValidate>
        <Field
          label="Nome"
          help="Nome exibido na navegação, nas vitrines e nos filtros do catálogo."
          error={nameError ?? serverFieldError(error, 'name')}
        >
          <input
            autoFocus
            value={values.name}
            onChange={(event) => setValues((current) => ({ ...current, name: event.target.value }))}
            maxLength={120}
            required
            aria-invalid={Boolean(nameError ?? serverFieldError(error, 'name'))}
          />
        </Field>
        <fieldset className="sf-category-image-fieldset">
          <legend>Imagem da categoria</legend>
          <div className="sf-category-image-preview-card">
            {imagePreview ? (
              <img className="sf-category-image-preview" src={imagePreview} alt={values.imageAlt || 'Prévia da categoria'} />
            ) : (
              <div className="sf-category-image-empty" aria-hidden="true">
                <span className="material-symbols-outlined">image</span>
                <span>Nenhuma imagem selecionada</span>
              </div>
            )}
            <p>{values.imageFile ? 'Nova imagem selecionada. Ela será enviada ao salvar.' : imagePreview ? 'Imagem atual da categoria.' : 'A imagem aparecerá na navegação e nas vitrines da loja.'}</p>
          </div>
          {canUploadImage && (
            <Field label="Enviar imagem" help="JPEG ou PNG de até 5 MB. Recomendado: 1200 × 1500 px (proporção 4:5). A imagem é armazenada pelo sistema ao salvar a categoria.">
              <input
                className="sf-category-file-input"
                type="file"
                accept="image/jpeg,image/png"
                onChange={(event) => setValues((current) => ({
                  ...current,
                  imageFile: event.target.files?.[0] ?? null,
                  imageUrl: '',
                }))}
              />
            </Field>
          )}
          <Field label="URL da imagem" help="Use apenas se a imagem já estiver publicada em uma URL HTTPS. Ao escolher um arquivo, a URL é substituída." error={serverFieldError(error, 'imageUrl')}><input type="url" value={values.imageUrl} onChange={(event) => setValues((current) => ({ ...current, imageUrl: event.target.value, imageFile: null }))} maxLength={2048} placeholder="https://..." /></Field>
          <Field label="Texto alternativo" help="Descreva objetivamente o conteúdo da imagem para leitores de tela." error={serverFieldError(error, 'imageAlt')}><input value={values.imageAlt} onChange={(event) => setValues((current) => ({ ...current, imageAlt: event.target.value }))} maxLength={180} required={Boolean(values.imageFile || values.imageUrl)} aria-invalid={Boolean((values.imageFile || values.imageUrl) && !values.imageAlt.trim())} /></Field>
          {(values.imageFile || values.imageUrl) && !values.imageAlt.trim() && <small className="sf-field-error">Informe o texto alternativo da imagem.</small>}
          {(values.imageFile || values.imageUrl) && <Button type="button" variant="ghost" onClick={() => setValues((current) => ({ ...current, imageFile: null, imageUrl: '', imageAlt: '' }))}>Remover imagem</Button>}
        </fieldset>
        <Field
          label="Categoria pai"
          help="Deixe vazio para uma categoria raiz ou escolha onde a subcategoria será exibida."
          error={serverFieldError(error, 'parentId')}
        >
          <select
            value={values.parentId}
            onChange={(event) => setValues((current) => ({ ...current, parentId: event.target.value }))}
          >
            <option value="">Nenhuma (categoria raiz)</option>
            {categories
              .filter((item) => item.id !== category?.id && !item.parentId)
              .map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select>
        </Field>
        <Field
          label="Descrição"
          help="Resumo interno que esclarece quais produtos pertencem a esta categoria."
          error={serverFieldError(error, 'description')}
        >
          <textarea
            value={values.description}
            onChange={(event) => setValues((current) => ({ ...current, description: event.target.value }))}
            maxLength={500}
          />
        </Field>
        {requestError && <div className="sf-alert" role="alert">{requestError}</div>}
      </form>
    </Modal>
  );
}
