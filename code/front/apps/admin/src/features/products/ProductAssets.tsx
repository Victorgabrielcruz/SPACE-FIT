import { ApiClientError } from '@space-fit/api-client';
import type { AdminProductResponse, AdminVariantResponse } from '@space-fit/contracts';
import { Button, Field, Modal, StatusBadge } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { money } from '../../view-models/format';
import { generateSku } from './sku';

const emptyVariant = { sku: '', color: '', size: '', barcode: '', cost: '', price: '' };
const MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024;
const ACCEPTED_IMAGE_TYPES = new Set(['image/jpeg', 'image/png']);

export function ProductAssets({ product }: { product: AdminProductResponse }) {
  const { can } = useAuth();
  const qc = useQueryClient();
  const [variant, setVariant] = useState(emptyVariant);
  const [skuManuallyEdited, setSkuManuallyEdited] = useState(false);
  const [editingVariantId, setEditingVariantId] = useState<string | null>(null);
  const [variantOpen, setVariantOpen] = useState(false);
  const [variantSearch, setVariantSearch] = useState('');
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [removeImageId, setRemoveImageId] = useState<string | null>(null);
  const [removeVariantId, setRemoveVariantId] = useState<string | null>(null);
  const refresh = () => void qc.invalidateQueries({ queryKey: ['product', product.id] });
  const stocks = useQuery({
    queryKey: ['stock', 'variants', product.variants.map((item) => item.id)],
    queryFn: ({ signal }) => api.admin.listStocks(product.variants.map((item) => item.id), signal),
    enabled: can('STOCK_READ') && product.variants.length > 0,
    retry: false,
  });
  const stockByVariant = useMemo(() => new Map(stocks.data?.map((item) => [item.productVariantId, item]) ?? []), [stocks.data]);
  const visibleVariants = product.variants.filter((item) => `${item.sku} ${item.color} ${item.size}`.toLocaleLowerCase('pt-BR').includes(variantSearch.toLocaleLowerCase('pt-BR')));
  const generatedVariantSku = useMemo(() => generateSku({
    productName: product.name,
    color: variant.color,
    size: variant.size,
    existingSkus: product.variants.filter((item) => item.id !== editingVariantId).map((item) => item.sku),
  }), [editingVariantId, product.name, product.variants, variant.color, variant.size]);

  useEffect(() => {
    if (!variantOpen || editingVariantId || skuManuallyEdited) return;
    setVariant((current) => current.sku === generatedVariantSku ? current : { ...current, sku: generatedVariantSku });
  }, [editingVariantId, generatedVariantSku, skuManuallyEdited, variantOpen]);

  const saveVariant = useMutation({
    mutationFn: () => {
      const body = { sku: variant.sku.trim(), color: variant.color.trim(), size: variant.size.trim(), barcode: variant.barcode.trim() || null, cost: Number(variant.cost), price: variant.price ? Number(variant.price) : null };
      return editingVariantId ? api.admin.updateVariant(editingVariantId, body) : api.admin.addVariant(product.id, body);
    },
    onSuccess: () => { closeVariant(); refresh(); },
  });
  const toggleVariant = useMutation({ mutationFn: ({ id, active }: { id: string; active: boolean }) => api.admin.updateVariantStatus(id, { active }), onSuccess: refresh });
  const upload = useMutation({
    mutationFn: () => {
      if (!imageFile) return Promise.reject(new Error('Selecione uma imagem.'));
      if (!ACCEPTED_IMAGE_TYPES.has(imageFile.type)) return Promise.reject(new Error('Envie uma imagem JPEG ou PNG válida.'));
      if (imageFile.size > MAX_IMAGE_SIZE_BYTES) return Promise.reject(new Error('A imagem deve ter no máximo 5 MB.'));
      return api.admin.uploadImage(product.id, imageFile, product.images.length);
    },
    onSuccess: () => { setImageFile(null); refresh(); },
  });
  const primary = useMutation({ mutationFn: (imageId: string) => api.admin.setPrimaryImage(product.id, imageId), onSuccess: refresh });
  const remove = useMutation({ mutationFn: (imageId: string) => api.admin.removeImage(product.id, imageId), onSuccess: () => { setRemoveImageId(null); refresh(); } });
  const removeVariant = useMutation({ mutationFn: (variantId: string) => api.admin.deleteVariant(variantId), onSuccess: () => { setRemoveVariantId(null); refresh(); } });
  const reorder = useMutation({
    mutationFn: ({ imageId, direction }: { imageId: string; direction: -1 | 1 }) => {
      const ids = product.images.map((item) => item.id);
      const index = ids.indexOf(imageId);
      const target = index + direction;
      [ids[index], ids[target]] = [ids[target]!, ids[index]!];
      return api.admin.reorderImages(product.id, { imageIds: ids });
    },
    onSuccess: refresh,
  });
  function closeVariant() {
    setVariantOpen(false);
    setEditingVariantId(null);
    setVariant(emptyVariant);
    setSkuManuallyEdited(false);
    saveVariant.reset();
  }
  function editVariant(item?: AdminVariantResponse) {
    setEditingVariantId(item?.id ?? null);
    setVariant(item ? { sku: item.sku, color: item.color, size: item.size, barcode: item.barcode ?? '', cost: String(item.cost), price: item.price == null ? '' : String(item.price) } : emptyVariant);
    setSkuManuallyEdited(Boolean(item));
    setVariantOpen(true);
  }
  function regenerateVariantSku() {
    setSkuManuallyEdited(false);
    if (generatedVariantSku) setVariant((current) => ({ ...current, sku: generatedVariantSku }));
  }
  function submitVariant(event: FormEvent) { event.preventDefault(); saveVariant.mutate(); }
  function submitImage(event: FormEvent) { event.preventDefault(); upload.mutate(); }
  const error = toggleVariant.error ?? upload.error ?? primary.error ?? remove.error ?? removeVariant.error ?? reorder.error;
  const errorMessage = error instanceof ApiClientError ? error.response?.message : error ? 'Não foi possível concluir a operação.' : null;

  return <div className="sf-assets-sections">
    <section id="gestao-variantes" className="sf-editor-section">
      <header><span className="material-symbols-outlined" aria-hidden="true">layers</span><div><h2>3. Gestão de variantes & estoque</h2><p>Grade de tamanhos e paleta de cores ativas</p></div></header>
      <div className="sf-variant-toolbar"><label className="sf-catalog-search"><span className="material-symbols-outlined" aria-hidden="true">search</span><span className="sr-only">Buscar variante</span><input value={variantSearch} onChange={(event) => setVariantSearch(event.target.value)} placeholder="Buscar SKU, cor ou tamanho" /></label>{can('VARIANT_MANAGE') && <Button onClick={() => editVariant()}><span className="material-symbols-outlined" aria-hidden="true">add</span>Nova variante</Button>}</div>
      {!product.variants.length ? <div className="sf-inline-empty"><strong>Produto sem variantes</strong><p>Adicione uma combinação de SKU, cor e tamanho.</p></div> : <div className="sf-variant-table-wrap"><table className="sf-variant-table"><thead><tr><th>SKU variante</th><th>Cor</th><th>Tam.</th><th>Preço unit.</th><th>Custo</th><th>Lucro unit.</th><th>Estoque</th><th>Status</th><th><span className="sr-only">Ações</span></th></tr></thead><tbody>{visibleVariants.map((item) => {
        const stock = stockByVariant.get(item.id);
        const effectiveUnitPrice = item.price ?? product.promotionalPrice ?? product.price;
        const unitProfit = effectiveUnitPrice - item.cost;
        const priceSource = item.price != null ? 'Específico' : product.promotionalPrice != null ? 'Promoção' : 'Padrão';
		return <tr key={item.id}><td className="sf-code"><strong>{item.sku}</strong>{item.primary && <small>Principal</small>}</td><td>{item.color}</td><td>{item.size}</td><td>{money.format(effectiveUnitPrice)} <small>{priceSource}</small></td><td>{money.format(item.cost)}</td><td><span className={unitProfit < 0 ? 'sf-profit-negative' : 'sf-profit-positive'}>{money.format(unitProfit)}</span></td><td>{stock ? <span className={stock.lowStock ? 'sf-stock-low' : ''}>{stock.availableQuantity} un · {stock.lowStock ? 'Baixo estoque' : 'Em estoque'}</span> : can('STOCK_READ') ? 'Carregando…' : 'Sem acesso'}</td><td><label className="sf-compact-switch"><input type="checkbox" checked={item.active} onChange={(event) => toggleVariant.mutate({ id: item.id, active: event.target.checked })} disabled={!can('VARIANT_MANAGE') || toggleVariant.isPending} /><span>{item.active ? 'Ativa' : 'Inativa'}</span></label></td><td>{can('VARIANT_MANAGE') && <><Button variant="ghost" onClick={() => editVariant(item)} aria-label={`Editar variante ${item.sku}`}><span className="material-symbols-outlined" aria-hidden="true">edit</span></Button><Button variant="ghost" onClick={() => setRemoveVariantId(item.id)} disabled={product.active && product.variants.length === 1} aria-label={`Excluir variante ${item.sku}`}><span className="material-symbols-outlined" aria-hidden="true">delete</span></Button></>}</td></tr>;
      })}</tbody></table></div>}
      <footer className="sf-variant-summary"><span>Exibindo {visibleVariants.length} de {product.variants.length} variações registradas</span>{can('STOCK_READ') && <strong>{(stocks.data ?? []).reduce((sum, item) => sum + item.availableQuantity, 0)} unidades disponíveis</strong>}</footer>
    </section>

    <section id="galeria-imagens" className="sf-editor-section">
      <header><span className="material-symbols-outlined" aria-hidden="true">photo_library</span><div><h2>Galeria de imagens</h2><p>Ordem e imagem principal do produto</p></div><StatusBadge tone="accent">Proporção 4:6</StatusBadge></header>
      {!product.images.length && <div className="sf-inline-empty"><strong>Produto sem imagem</strong><p>Envie JPEG ou PNG para preencher a vitrine.</p></div>}
      <div className="sf-editor-image-grid">{product.images.map((item, index) => <article key={item.id}><div className="sf-editor-image-frame"><img src={item.url} alt={`Imagem ${index + 1} de ${product.name}`} /><span>{item.primary ? 'Principal' : String(index + 1).padStart(2, '0')}</span></div><div className="sf-image-actions">{can('IMAGE_MANAGE') && !item.primary && <Button variant="ghost" onClick={() => primary.mutate(item.id)}>Tornar principal</Button>}{can('IMAGE_MANAGE') && <><Button variant="ghost" disabled={index === 0} onClick={() => reorder.mutate({ imageId: item.id, direction: -1 })} aria-label="Mover imagem para trás">←</Button><Button variant="ghost" disabled={index === product.images.length - 1} onClick={() => reorder.mutate({ imageId: item.id, direction: 1 })} aria-label="Mover imagem para frente">→</Button><Button variant="danger" onClick={() => setRemoveImageId(item.id)}>Remover</Button></>}</div></article>)}</div>
      {can('IMAGE_MANAGE') && <form className="sf-upload-box" onSubmit={submitImage}><span className="sf-upload-box-icon material-symbols-outlined" aria-hidden="true">add_photo_alternate</span><div><strong>Adicionar foto</strong><small>JPEG ou PNG, até 5 MB</small></div><input id={`product-image-${product.id}`} className="sr-only" aria-label="Selecionar imagem" type="file" accept="image/jpeg,image/png" onChange={(event) => { setImageFile(event.target.files?.[0] ?? null); upload.reset(); }} required /><label className={`sf-image-picker${imageFile ? ' has-file' : ''}`} htmlFor={`product-image-${product.id}`} title={imageFile?.name}><span className="material-symbols-outlined" aria-hidden="true">upload</span><span>{imageFile?.name ?? 'Selecionar imagem'}</span><small>{imageFile ? 'Trocar arquivo' : 'Escolher arquivo'}</small></label><Button type="submit" busy={upload.isPending} disabled={!imageFile || upload.isPending}><span className="material-symbols-outlined" aria-hidden="true">cloud_upload</span>Enviar imagem</Button></form>}
      {errorMessage && <div className="sf-alert" role="alert">{errorMessage}</div>}
    </section>

    <Modal surfaceClassName="sf-variant-modal" open={variantOpen} title={editingVariantId ? 'Editar variante' : 'Nova variante'} onClose={() => !saveVariant.isPending && closeVariant()} actions={<><Button variant="secondary" onClick={closeVariant} disabled={saveVariant.isPending}>Cancelar</Button><Button type="submit" form="variant-form" busy={saveVariant.isPending}>Salvar variante</Button></>}>
      <form id="variant-form" className="sf-modal-form sf-modal-form--two" onSubmit={submitVariant}><Field label="SKU *" help="Código único da variante. É gerado pelo produto, cor e tamanho, mas pode ser ajustado manualmente."><span className="sf-input-with-action"><input autoFocus value={variant.sku} onChange={(event) => { setSkuManuallyEdited(true); setVariant((current) => ({ ...current, sku: event.target.value })); }} pattern="[A-Za-z0-9][A-Za-z0-9._-]*" required /><button type="button" className="sf-field-action" onClick={regenerateVariantSku} disabled={!generatedVariantSku} aria-label="Gerar SKU novamente"><span className="material-symbols-outlined" aria-hidden="true">autorenew</span></button></span></Field><Field label="Código de barras" help="EAN, UPC ou outro código impresso, quando existir."><input value={variant.barcode} onChange={(event) => setVariant((current) => ({ ...current, barcode: event.target.value }))} /></Field><Field label="Cor *" help="Cor comercial que identifica esta combinação."><input value={variant.color} onChange={(event) => setVariant((current) => ({ ...current, color: event.target.value }))} required /></Field><Field label="Tamanho *" help="Tamanho, numeração ou dimensão desta variante."><input value={variant.size} onChange={(event) => setVariant((current) => ({ ...current, size: event.target.value }))} required /></Field><Field label="Custo *" help="Custo interno de aquisição ou produção desta unidade."><input type="number" min="0" step="0.01" value={variant.cost} onChange={(event) => setVariant((current) => ({ ...current, cost: event.target.value }))} required /></Field><Field label="Preço específico" help="Substitui o preço padrão do produto somente nesta variante."><input type="number" min="0" step="0.01" value={variant.price} onChange={(event) => setVariant((current) => ({ ...current, price: event.target.value }))} /></Field>{saveVariant.error && <div className="sf-alert is-wide" role="alert">{saveVariant.error instanceof ApiClientError ? saveVariant.error.response?.message : 'Falha ao salvar variante. Os dados foram preservados.'}</div>}</form>
    </Modal>
    <Modal open={Boolean(removeImageId)} title="Remover imagem" onClose={() => !remove.isPending && setRemoveImageId(null)} actions={<><Button variant="secondary" onClick={() => setRemoveImageId(null)} disabled={remove.isPending}>Cancelar</Button><Button variant="danger" busy={remove.isPending} onClick={() => removeImageId && remove.mutate(removeImageId)}>Remover</Button></>}><p>Esta imagem será removida permanentemente do produto. Deseja continuar?</p></Modal>
    <Modal open={Boolean(removeVariantId)} title="Excluir variante" onClose={() => !removeVariant.isPending && setRemoveVariantId(null)} actions={<><Button variant="secondary" onClick={() => setRemoveVariantId(null)} disabled={removeVariant.isPending}>Cancelar</Button><Button variant="danger" busy={removeVariant.isPending} onClick={() => removeVariantId && removeVariant.mutate(removeVariantId)}>Excluir</Button></>}><p>Esta ação exclui permanentemente a variante, seu estoque, movimentações, reservas e etiqueta associada.</p>{removeVariant.error && <div className="sf-alert" role="alert">{removeVariant.error instanceof ApiClientError ? removeVariant.error.response?.message : 'Não foi possível excluir a variante.'}</div>}</Modal>
  </div>;
}
