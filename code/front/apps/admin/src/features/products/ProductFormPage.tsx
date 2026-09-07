import { ApiClientError } from '@space-fit/api-client';
import type { CreateProductRequest } from '@space-fit/contracts';
import { Button, Field, PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { LoadingState, QueryError } from '../../components/AsyncState';
import { productQueries } from './queries';
import { ProductAssets } from './ProductAssets';

const empty = {
  categoryId: '',
  name: '',
  brand: 'SPACE FIT',
  description: '',
  price: '',
  promotionalPrice: '',
  sku: '',
  color: '',
  size: '',
  barcode: '',
  cost: '',
  variantPrice: '',
};
export function ProductFormPage() {
  const { productId } = useParams();
  const editing = Boolean(productId);
  const navigate = useNavigate();
  const qc = useQueryClient();
  const [form, setForm] = useState(empty);
  const detail = useQuery({
    queryKey: ['product', productId],
    queryFn: ({ signal }) => productQueries.detail(productId!, signal),
    enabled: editing,
  });
  const categories = useQuery({
    queryKey: ['categories'],
    queryFn: ({ signal }) => api.admin.listCategories(signal),
  });
  useEffect(() => {
    if (detail.data)
      setForm((v) => ({
        ...v,
        categoryId: detail.data.categoryId,
        name: detail.data.name,
        brand: detail.data.brand ?? '',
        description: detail.data.description ?? '',
        price: String(detail.data.price),
        promotionalPrice:
          detail.data.promotionalPrice == null ? '' : String(detail.data.promotionalPrice),
      }));
  }, [detail.data]);
  const save = useMutation({
    mutationFn: () => {
      const common = {
        categoryId: form.categoryId,
        name: form.name,
        brand: form.brand || null,
        description: form.description || null,
        price: Number(form.price),
        promotionalPrice: form.promotionalPrice ? Number(form.promotionalPrice) : null,
      };
      if (productId) return api.admin.updateProduct(productId, common);
      const body: CreateProductRequest = {
        ...common,
        variants: [
          {
            sku: form.sku,
            color: form.color,
            size: form.size,
            barcode: form.barcode || null,
            cost: Number(form.cost),
            price: form.variantPrice ? Number(form.variantPrice) : null,
          },
        ],
      };
      return api.admin.createProduct(body);
    },
    onSuccess: (p) => {
      void qc.invalidateQueries({ queryKey: ['products'] });
      navigate(`/products/${p.id}/edit`, { replace: true });
    },
  });
  function set(name: keyof typeof empty, value: string) {
    setForm((v) => ({ ...v, [name]: value }));
  }
  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }
  if (detail.isLoading) return <LoadingState />;
  if (detail.error) return <QueryError error={detail.error} retry={() => void detail.refetch()} />;
  const errors =
    save.error instanceof ApiClientError ? (save.error.response?.fieldErrors ?? []) : [];
  const fieldError = (field: string) => errors.find((x) => x.field.endsWith(field))?.message;
  return (
    <>
      <PageHeader
        eyebrow="Catálogo boutique"
        title={editing ? 'Editar produto' : 'Novo produto'}
        description="Dados e regras seguem os DTOs públicos do Catalog."
        actions={
          detail.data ? (
            <StatusBadge tone={detail.data.active ? 'success' : 'neutral'}>
              {detail.data.active ? 'Ativo' : 'Inativo'}
            </StatusBadge>
          ) : undefined
        }
      />
      <form onSubmit={submit}>
        <Surface className="sf-form">
          <Field label="Nome" error={fieldError('name')}>
            <input
              value={form.name}
              onChange={(e) => set('name', e.target.value)}
              maxLength={180}
              required
            />
          </Field>
          <Field label="Categoria" error={fieldError('categoryId')}>
            <select
              value={form.categoryId}
              onChange={(e) => set('categoryId', e.target.value)}
              required
            >
              <option value="">Selecione</option>
              {categories.data?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Marca">
            <input
              value={form.brand}
              onChange={(e) => set('brand', e.target.value)}
              maxLength={120}
            />
          </Field>
          <Field label="Preço base" error={fieldError('price')}>
            <input
              inputMode="decimal"
              type="number"
              min="0"
              step="0.01"
              value={form.price}
              onChange={(e) => set('price', e.target.value)}
              required
            />
          </Field>
          <Field label="Preço promocional">
            <input
              inputMode="decimal"
              type="number"
              min="0"
              step="0.01"
              value={form.promotionalPrice}
              onChange={(e) => set('promotionalPrice', e.target.value)}
            />
          </Field>
          <Field label="Descrição">
            <textarea
              value={form.description}
              onChange={(e) => set('description', e.target.value)}
              maxLength={10000}
            />
          </Field>
          {!editing && (
            <>
              <h2 className="is-wide">Variante inicial</h2>
              <Field label="SKU">
                <input
                  value={form.sku}
                  onChange={(e) => set('sku', e.target.value)}
                  pattern="[A-Za-z0-9][A-Za-z0-9._-]*"
                  required
                />
              </Field>
              <Field label="Cor">
                <input value={form.color} onChange={(e) => set('color', e.target.value)} required />
              </Field>
              <Field label="Tamanho">
                <input value={form.size} onChange={(e) => set('size', e.target.value)} required />
              </Field>
              <Field label="Barcode">
                <input value={form.barcode} onChange={(e) => set('barcode', e.target.value)} />
              </Field>
              <Field label="Custo">
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={form.cost}
                  onChange={(e) => set('cost', e.target.value)}
                  required
                />
              </Field>
              <Field label="Preço específico">
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={form.variantPrice}
                  onChange={(e) => set('variantPrice', e.target.value)}
                />
              </Field>
            </>
          )}{' '}
          {save.isError && (
            <div className="sf-alert is-wide" role="alert">
              {save.error instanceof ApiClientError
                ? save.error.response?.message
                : 'Falha de rede ao salvar.'}
            </div>
          )}
          <div className="is-wide sf-page-actions">
            <Button type="submit" busy={save.isPending}>
              Salvar produto
            </Button>
            <Button type="button" variant="secondary" onClick={() => navigate('/products')}>
              Voltar
            </Button>
          </div>
        </Surface>
      </form>
      {editing && detail.data && <ProductAssets product={detail.data} />}
    </>
  );
}
