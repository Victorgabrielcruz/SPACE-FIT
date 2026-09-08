import { ApiClientError } from '@space-fit/api-client';
import type { AdminCategoryResponse } from '@space-fit/contracts';
import { Button, Field, Modal } from '@space-fit/ui';
import { useEffect, useState, type FormEvent } from 'react';

export interface CategoryFormValues {
  name: string;
  description: string;
  parentId: string;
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
}

const emptyValues: CategoryFormValues = { name: '', description: '', parentId: '' };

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
}: CategoryFormModalProps) {
  const [values, setValues] = useState(emptyValues);
  const [nameError, setNameError] = useState<string>();

  useEffect(() => {
    if (!open) return;
    setValues(category
      ? { name: category.name, description: category.description ?? '', parentId: category.parentId ?? '' }
      : { ...emptyValues, parentId: initialParentId });
    setNameError(undefined);
  }, [category, initialParentId, open]);

  function submit(event: FormEvent) {
    event.preventDefault();
    const name = values.name.trim();
    if (!name) {
      setNameError('Informe o nome da categoria.');
      return;
    }
    setNameError(undefined);
    onSubmit({ ...values, name, description: values.description.trim() });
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
