import { ApiClientError } from '@space-fit/api-client';
import type { AdminProductResponse } from '@space-fit/contracts';
import { Button, Field, StatusBadge, Surface } from '@space-fit/ui';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';

export function ProductAssets({ product }: { product: AdminProductResponse }) {
  const { can } = useAuth();
  const qc = useQueryClient();
  const [variant, setVariant] = useState({
    sku: '',
    color: '',
    size: '',
    barcode: '',
    cost: '',
    price: '',
  });
  const [editingVariantId, setEditingVariantId] = useState<string | null>(null);
  const [imageUrl, setImageUrl] = useState('');
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [editingImageId, setEditingImageId] = useState<string | null>(null);
  const refresh = () => void qc.invalidateQueries({ queryKey: ['product', product.id] });
  const saveVariant = useMutation({
    mutationFn: () =>
      editingVariantId
        ? api.admin.updateVariant(editingVariantId, {
            sku: variant.sku,
            color: variant.color,
            size: variant.size,
            barcode: variant.barcode || null,
            cost: Number(variant.cost),
            price: variant.price ? Number(variant.price) : null,
          })
        : api.admin.addVariant(product.id, {
            sku: variant.sku,
            color: variant.color,
            size: variant.size,
            barcode: variant.barcode || null,
            cost: Number(variant.cost),
            price: variant.price ? Number(variant.price) : null,
          }),
    onSuccess: () => {
      setVariant({ sku: '', color: '', size: '', barcode: '', cost: '', price: '' });
      setEditingVariantId(null);
      refresh();
    },
  });
  const toggleVariant = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) =>
      api.admin.updateVariantStatus(id, { active }),
    onSuccess: refresh,
  });
  const saveImage = useMutation({
    mutationFn: () =>
      editingImageId
        ? api.admin.updateImage(product.id, editingImageId, { url: imageUrl })
        : imageFile
          ? api.admin.uploadImage(product.id, imageFile, product.images.length)
          : Promise.reject(new Error('Selecione uma imagem.')),
    onSuccess: () => {
      setImageUrl('');
      setImageFile(null);
      setEditingImageId(null);
      refresh();
    },
  });
  const primary = useMutation({
    mutationFn: (imageId: string) => api.admin.setPrimaryImage(product.id, imageId),
    onSuccess: refresh,
  });
  const remove = useMutation({
    mutationFn: (imageId: string) => api.admin.removeImage(product.id, imageId),
    onSuccess: refresh,
  });
  const reorder = useMutation({
    mutationFn: ({ imageId, direction }: { imageId: string; direction: -1 | 1 }) => {
      const ids = product.images.map((item) => item.id);
      const index = ids.indexOf(imageId);
      const target = index + direction;
      const currentId = ids[index]!;
      const targetId = ids[target]!;
      ids[index] = targetId;
      ids[target] = currentId;
      return api.admin.reorderImages(product.id, { imageIds: ids });
    },
    onSuccess: refresh,
  });
  const error =
    saveVariant.error ??
    toggleVariant.error ??
    saveImage.error ??
    primary.error ??
    remove.error ??
    reorder.error;
  const message =
    error instanceof ApiClientError ? error.response?.message : error ? 'Falha de rede.' : null;
  const set = (key: keyof typeof variant, value: string) =>
    setVariant((current) => ({ ...current, [key]: value }));
  function submitVariant(event: FormEvent) {
    event.preventDefault();
    saveVariant.mutate();
  }
  function submitImage(event: FormEvent) {
    event.preventDefault();
    saveImage.mutate();
  }
  return (
    <div className="sf-grid-two" style={{ marginTop: 20 }}>
      <Surface style={{ padding: 22 }}>
        <h2>Variantes</h2>
        <div className="sf-detail-list">
          {product.variants.map((item) => (
            <div key={item.id}>
              <dt>
                {item.sku} · {item.color} · {item.size}
              </dt>
              <dd>
                <StatusBadge tone={item.active ? 'success' : 'neutral'}>
                  {item.active ? 'Ativa' : 'Inativa'}
                </StatusBadge>{' '}
                {can('VARIANT_MANAGE') && (
                  <>
                    <Button
                      variant="ghost"
                      onClick={() => {
                        setEditingVariantId(item.id);
                        setVariant({
                          sku: item.sku,
                          color: item.color,
                          size: item.size,
                          barcode: item.barcode ?? '',
                          cost: String(item.cost),
                          price: item.price == null ? '' : String(item.price),
                        });
                      }}
                    >
                      Editar
                    </Button>
                    <Button
                      variant="secondary"
                      onClick={() => toggleVariant.mutate({ id: item.id, active: !item.active })}
                    >
                      {item.active ? 'Desativar' : 'Ativar'}
                    </Button>
                  </>
                )}
              </dd>
            </div>
          ))}
        </div>
        {can('VARIANT_MANAGE') && (
          <form
            className="sf-form"
            onSubmit={submitVariant}
            style={{ gridTemplateColumns: '1fr 1fr', marginTop: 18 }}
          >
            <h3 className="is-wide">
              {editingVariantId ? 'Editar variante' : 'Adicionar variante'}
            </h3>
            <Field label="SKU">
              <input value={variant.sku} onChange={(e) => set('sku', e.target.value)} required />
            </Field>
            <Field label="Cor">
              <input
                value={variant.color}
                onChange={(e) => set('color', e.target.value)}
                required
              />
            </Field>
            <Field label="Tamanho">
              <input value={variant.size} onChange={(e) => set('size', e.target.value)} required />
            </Field>
            <Field label="Barcode">
              <input value={variant.barcode} onChange={(e) => set('barcode', e.target.value)} />
            </Field>
            <Field label="Custo">
              <input
                type="number"
                min="0"
                step="0.01"
                value={variant.cost}
                onChange={(e) => set('cost', e.target.value)}
                required
              />
            </Field>
            <Field label="Preço específico">
              <input
                type="number"
                min="0"
                step="0.01"
                value={variant.price}
                onChange={(e) => set('price', e.target.value)}
              />
            </Field>
            <Button className="is-wide" type="submit" busy={saveVariant.isPending}>
              {editingVariantId ? 'Salvar variante' : 'Adicionar variante'}
            </Button>
            {editingVariantId && (
              <Button
                className="is-wide"
                type="button"
                variant="secondary"
                onClick={() => {
                  setEditingVariantId(null);
                  setVariant({ sku: '', color: '', size: '', barcode: '', cost: '', price: '' });
                }}
              >
                Cancelar edição
              </Button>
            )}
          </form>
        )}
      </Surface>
      <Surface style={{ padding: 22 }}>
        <h2>Imagens</h2>
        <div className="sf-image-grid">
          {product.images.map((item, index) => (
            <article key={item.id}>
              <img src={item.url} alt="" />
              <div>
                {item.primary && <StatusBadge tone="accent">Principal</StatusBadge>}
                {can('IMAGE_MANAGE') && !item.primary && (
                  <Button variant="secondary" onClick={() => primary.mutate(item.id)}>
                    Definir principal
                  </Button>
                )}
                {can('IMAGE_MANAGE') && (
                  <>
                    <Button
                      variant="ghost"
                      onClick={() => {
                        setEditingImageId(item.id);
                        setImageUrl(item.url);
                      }}
                    >
                      Editar URL
                    </Button>
                    <Button
                      variant="ghost"
                      disabled={index === 0}
                      onClick={() => reorder.mutate({ imageId: item.id, direction: -1 })}
                    >
                      Anterior
                    </Button>
                    <Button
                      variant="ghost"
                      disabled={index === product.images.length - 1}
                      onClick={() => reorder.mutate({ imageId: item.id, direction: 1 })}
                    >
                      Próxima
                    </Button>
                    <Button variant="danger" onClick={() => remove.mutate(item.id)}>
                      Remover
                    </Button>
                  </>
                )}
              </div>
            </article>
          ))}
        </div>
        {can('IMAGE_MANAGE') && (
          <form
            className="sf-form"
            onSubmit={submitImage}
            style={{ gridTemplateColumns: '1fr', marginTop: 18 }}
          >
            {editingImageId ? (
              <Field label="URL da imagem">
                <input
                  type="url"
                  value={imageUrl}
                  onChange={(e) => setImageUrl(e.target.value)}
                  required
                />
              </Field>
            ) : (
              <Field label="Arquivo da imagem">
                <input
                  type="file"
                  accept="image/jpeg,image/png"
                  onChange={(event) => setImageFile(event.target.files?.[0] ?? null)}
                  required
                />
              </Field>
            )}
            <Button type="submit" busy={saveImage.isPending}>
              {editingImageId ? 'Salvar URL' : 'Enviar imagem'}
            </Button>
            {editingImageId && (
              <Button
                type="button"
                variant="secondary"
                onClick={() => {
                  setEditingImageId(null);
                  setImageUrl('');
                  setImageFile(null);
                }}
              >
                Cancelar edição
              </Button>
            )}
          </form>
        )}
        {message && (
          <div className="sf-alert" role="alert">
            {message}
          </div>
        )}
      </Surface>
    </div>
  );
}
