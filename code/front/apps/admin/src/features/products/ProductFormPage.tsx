import { ApiClientError } from '@space-fit/api-client';
import type { CreateProductRequest } from '@space-fit/contracts';
import { Button, Field, Modal, StatusBadge } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant, money } from '../../view-models/format';
import { productQueries } from './queries';
import { ProductAssets } from './ProductAssets';
import { InitialVariantsModal } from './InitialVariantsModal';
import { buildVariantRows, type InitialVariantSelection } from './initial-variants';
import { calculateMarkupPercentage, calculateProfit, calculateSalePrice } from './pricing';

const empty = { categoryId: '', name: '', brand: 'OUSE FLOW', description: '', tags: '', price: '', promotionalPrice: '', markupPercentage: '', cost: '' };

export function ProductFormPage() {
  const { productId } = useParams();
  const editing = Boolean(productId);
  const navigate = useNavigate();
  const qc = useQueryClient();
  const [form, setForm] = useState(empty);
  const [dirty, setDirty] = useState(false);
  const [priceManuallyEdited, setPriceManuallyEdited] = useState(false);
  const [statusConfirmationOpen, setStatusConfirmationOpen] = useState(false);
  const [variantsOpen, setVariantsOpen] = useState(false);
  const [initialVariants, setInitialVariants] = useState<InitialVariantSelection[]>([]);
  const [variantsError, setVariantsError] = useState<string | null>(null);
  const hydratedId = useRef<string | null>(null);
  const detail = useQuery({ queryKey: ['product', productId], queryFn: ({ signal }) => productQueries.detail(productId!, signal), enabled: editing });
  const categories = useQuery({ queryKey: ['categories'], queryFn: ({ signal }) => api.admin.listCategories(signal) });
  const catalogFacets = useQuery({ queryKey: ['catalog-facets'], queryFn: ({ signal }) => api.catalog.getFacets(signal), enabled: !editing, retry: false });
  const suggestedColors = useMemo(() => catalogFacets.data?.colors.map((color) => color.value) ?? [], [catalogFacets.data?.colors]);
  const initialVariantRows = useMemo(() => buildVariantRows(form.name, initialVariants), [form.name, initialVariants]);

  useEffect(() => {
    if (detail.data && hydratedId.current !== detail.data.id) {
      hydratedId.current = detail.data.id;
      const referenceCost = detail.data.variants[0]?.cost == null ? '' : String(detail.data.variants[0].cost);
      const price = String(detail.data.price);
      setForm((current) => ({ ...current, categoryId: detail.data.categoryId, name: detail.data.name, brand: detail.data.brand ?? '', description: detail.data.description ?? '', tags: detail.data.tags.join(', '), price, promotionalPrice: detail.data.promotionalPrice == null ? '' : String(detail.data.promotionalPrice), cost: referenceCost, markupPercentage: calculateMarkupPercentage(referenceCost, price) }));
      setPriceManuallyEdited(true);
      setDirty(false);
    }
  }, [detail.data]);
  useEffect(() => {
    const beforeUnload = (event: BeforeUnloadEvent) => {
      if (!dirty) return;
      event.preventDefault();
    };
    window.addEventListener('beforeunload', beforeUnload);
    return () => window.removeEventListener('beforeunload', beforeUnload);
  }, [dirty]);
  useEffect(() => {
    if (priceManuallyEdited) return;
    const price = calculateSalePrice(form.cost, form.markupPercentage);
    setForm((current) => current.price === price ? current : { ...current, price });
  }, [form.cost, form.markupPercentage, priceManuallyEdited]);
  const save = useMutation({
    mutationFn: () => {
      const common = { categoryId: form.categoryId, name: form.name.trim(), brand: form.brand.trim() || null, description: form.description.trim() || null, tags: [...new Set(form.tags.split(',').map((tag) => tag.trim().toLocaleLowerCase('pt-BR')).filter(Boolean))], price: Number(form.price), promotionalPrice: form.promotionalPrice ? Number(form.promotionalPrice) : null };
      if (productId) return api.admin.updateProduct(productId, common);
      const variants = buildVariantRows(form.name, initialVariants).map((variant) => ({
        sku: variant.sku,
        color: variant.color,
        size: variant.size,
        barcode: null,
        cost: Number(form.cost),
        price: null,
        initialQuantity: variant.initialQuantity,
      }));
      const body: CreateProductRequest = { ...common, variants };
      return api.admin.createProduct(body);
    },
    onSuccess: (product) => {
      setDirty(false);
      void qc.invalidateQueries({ queryKey: ['products'] });
      void qc.invalidateQueries({ queryKey: ['product', product.id] });
      if (!editing) navigate(`/products/${product.id}/edit`, { replace: true });
    },
  });
  const status = useMutation({
    mutationFn: () => api.admin.updateProductStatus(productId!, { active: !detail.data!.active }),
    onSuccess: () => {
      setStatusConfirmationOpen(false);
      void qc.invalidateQueries({ queryKey: ['product', productId] });
      void qc.invalidateQueries({ queryKey: ['products'] });
    },
  });
  const featured = useMutation({
    mutationFn: (value: boolean) => api.admin.updateProductFeatured(productId!, { featured: value }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['product', productId] }),
  });
  function set(name: keyof typeof empty, value: string) {
    setDirty(true);
    setForm((current) => ({ ...current, [name]: value }));
  }
  function regeneratePrice() {
    setPriceManuallyEdited(false);
    const price = calculateSalePrice(form.cost, form.markupPercentage);
    if (price) set('price', price);
  }
  function submit(event: FormEvent) {
    event.preventDefault();
    if (!editing && initialVariants.length === 0) {
      setVariantsError('Selecione ao menos um tamanho e uma cor para criar as variantes.');
      setVariantsOpen(true);
      return;
    }
    save.mutate();
  }
  if (detail.isLoading) return <LoadingState label="Carregando produto" />;
  if (detail.error) return <QueryError error={detail.error} retry={() => void detail.refetch()} />;
  const errors = save.error instanceof ApiClientError ? (save.error.response?.fieldErrors ?? []) : [];
  const fieldError = (field: string) => errors.find((item) => item.field.endsWith(field))?.message;
  const projectedProfit = calculateProfit(form.cost, form.price);
  const referenceVariant = detail.data?.variants[0];
  const initialUnits = initialVariants.reduce((total, variant) => total + variant.initialQuantity, 0);

  return <section className="sf-product-editor">
    <Link className="sf-back-link" to="/products"><span className="material-symbols-outlined" aria-hidden="true">arrow_back</span>Voltar ao catálogo</Link>
    <header className="sf-editor-header"><div><div className="sf-editor-badges">{detail.data?.variants[0] && <span>SKU BASE: {detail.data.variants[0].sku}</span>}{detail.data && <StatusBadge tone={detail.data.active ? 'success' : 'neutral'}>{detail.data.active ? 'Ativo em linha' : 'Pausado'}</StatusBadge>}</div><h1>{editing ? `Editar Produto: ${detail.data?.name ?? ''}` : 'Novo produto'}</h1><p>{detail.data ? `Modificado em ${formatInstant(detail.data.updatedAt)}` : 'Cadastre os dados comerciais, as variantes e o estoque inicial.'}</p></div></header>
    <nav className="sf-editor-tabs" aria-label="Seções do formulário"><a href="#dados-gerais">Geral & preço</a>{editing && <a href="#gestao-variantes">Variantes ({detail.data?.variants.length ?? 0})</a>}{editing && <a href="#galeria-imagens">Mídia & lookbook</a>}</nav>

    <form onSubmit={submit} className="sf-editor-form">
      <section id="dados-gerais" className="sf-editor-section"><header><span className="material-symbols-outlined" aria-hidden="true">tune</span><div><h2>1. Informações gerais</h2><p>Identificação oficial de catálogo</p></div></header><div className="sf-editor-grid">
        <Field label="Nome comercial do produto *" help="Nome exibido no catálogo, nas buscas e nos canais de venda." error={fieldError('name')}><input value={form.name} onChange={(event) => set('name', event.target.value)} maxLength={180} required /></Field>
        <Field label="Categoria principal *" help="Define onde o produto aparece na navegação e nos filtros do catálogo." error={fieldError('categoryId')}><select value={form.categoryId} onChange={(event) => set('categoryId', event.target.value)} required><option value="">Selecione</option>{categories.data?.filter((category) => category.active).map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}</select></Field>
        <Field label="Marca / linha de confecção" help="Marca comercial ou linha à qual o produto pertence."><input value={form.brand} onChange={(event) => set('brand', event.target.value)} maxLength={120} /></Field>
        <Field label="Descrição comercial do produto" help="Texto que apresenta características, benefícios e diferenciais do produto."><textarea value={form.description} onChange={(event) => set('description', event.target.value)} maxLength={10000} /></Field>
		<Field label="Tags de busca" help="Termos separados por vírgula usados para localizar o produto no catálogo. Até 20 tags de 50 caracteres."><input value={form.tags} onChange={(event) => set('tags', event.target.value)} placeholder="legging, feminino, compressão" /></Field>
      </div></section>
      <section className="sf-editor-section"><header><span className="material-symbols-outlined" aria-hidden="true">payments</span><div><h2>2. Preço & margens operacionais</h2><p>Valores oficiais em reais</p></div></header><div className="sf-editor-grid sf-editor-grid--money">
        <Field label={editing ? 'Custo da variante de referência' : 'Custo unitário das variantes iniciais *'} help={editing ? `O custo pertence à variante${referenceVariant ? ` ${referenceVariant.sku}` : ''}. Para alterá-lo, edite a variante.` : 'Custo interno aplicado a todas as combinações criadas neste cadastro.'} error={fieldError('cost')}><input inputMode="decimal" type="number" min="0" step="0.01" value={form.cost} onChange={(event) => set('cost', event.target.value)} readOnly={editing} required={!editing} /></Field>
        <Field label="Acréscimo sobre o custo (%)" help="Percentual aplicado sobre o custo: preço = custo × (1 + percentual ÷ 100)."><input inputMode="decimal" type="number" min="0" step="0.01" value={form.markupPercentage} onChange={(event) => { setPriceManuallyEdited(false); set('markupPercentage', event.target.value); }} placeholder="Ex.: 50" /></Field>
        <Field label="Preço de venda sugerido *" help="Calculado automaticamente pelo custo e percentual. Uma edição manual pausa o cálculo automático." error={fieldError('price')}><span className="sf-input-with-action"><input inputMode="decimal" type="number" min="0" step="0.01" value={form.price} onChange={(event) => { setPriceManuallyEdited(true); set('price', event.target.value); }} required /><button type="button" className="sf-field-action" onClick={regeneratePrice} disabled={!form.cost.trim() || !form.markupPercentage.trim()} aria-label="Calcular preço de venda novamente"><span className="material-symbols-outlined" aria-hidden="true">calculate</span></button></span></Field>
        <Field label="Preço promocional" help="Valor temporário de oferta; deve ser menor ou igual ao preço de venda." error={fieldError('promotionalPrice')}><input inputMode="decimal" type="number" min="0" max={form.price || undefined} step="0.01" value={form.promotionalPrice} onChange={(event) => set('promotionalPrice', event.target.value)} /></Field>
      </div>{projectedProfit !== null && <div className={`sf-pricing-summary ${projectedProfit < 0 ? 'is-negative' : ''}`} role="status"><span className="material-symbols-outlined" aria-hidden="true">monitoring</span><div><small>Lucro bruto unitário estimado</small><strong>{money.format(projectedProfit)}</strong><span>Preço de venda menos custo, sem descontar impostos, taxas ou despesas.</span></div></div>}</section>
      {!editing && <section className="sf-editor-section"><header><span className="material-symbols-outlined" aria-hidden="true">layers</span><div><h2>3. Variantes & estoque inicial</h2><p>Monte a grade de tamanhos, cores e unidades disponíveis</p></div></header>{initialVariantRows.length === 0 ? <div className="sf-variant-builder-empty"><span className="material-symbols-outlined" aria-hidden="true">dataset</span><div><strong>Nenhuma variante configurada</strong><p>Selecione as cores e os tamanhos para gerar todas as combinações.</p></div><Button type="button" onClick={() => setVariantsOpen(true)}><span className="material-symbols-outlined" aria-hidden="true">add</span>Selecionar variantes</Button></div> : <><div className="sf-initial-variant-summary"><div><small>Combinações</small><strong>{initialVariantRows.length}</strong></div><div><small>Unidades iniciais</small><strong>{initialUnits}</strong></div><Button type="button" variant="secondary" onClick={() => setVariantsOpen(true)}><span className="material-symbols-outlined" aria-hidden="true">edit</span>Editar seleção</Button></div><div className="sf-initial-variant-preview">{initialVariantRows.map((variant) => <span key={`${variant.color}-${variant.size}`}><strong>{variant.color} · {variant.size}</strong><small>{variant.sku} · {variant.initialQuantity} un.</small></span>)}</div></>}{variantsError && <div className="sf-alert" role="alert">{variantsError}</div>}</section>}
      {editing && <section className="sf-editor-section sf-featured-section"><header><span className="material-symbols-outlined" aria-hidden="true">category</span><div><h2>Vitrine & destaque</h2><p>E-commerce</p></div></header><label className="sf-switch-row"><span><strong>Produto em destaque na home</strong><small>Exibido na vitrine editorial principal</small></span><input type="checkbox" checked={detail.data?.featured ?? false} onChange={(event) => featured.mutate(event.target.checked)} disabled={featured.isPending} /></label></section>}
      {save.error && <div className="sf-alert" role="alert">{save.error instanceof ApiClientError ? save.error.response?.message : 'Falha de rede ao salvar. Seus dados foram preservados.'}</div>}
      <div className="sf-editor-actions"><Button type="button" variant="secondary" onClick={() => navigate('/products')}>Cancelar / voltar</Button>{editing && <Button type="button" variant="danger" onClick={() => setStatusConfirmationOpen(true)}>{detail.data?.active ? 'Desativar produto' : 'Ativar produto'}</Button>}<span className="sf-save-state" role="status"><span className="material-symbols-outlined" aria-hidden="true">{dirty ? 'edit_note' : 'check_circle'}</span>{dirty ? 'Alterações não salvas' : 'Todas as alterações salvas'}</span><Button type="submit" busy={save.isPending}><span className="material-symbols-outlined" aria-hidden="true">save</span>Salvar alterações</Button></div>
    </form>
    {editing && detail.data && <ProductAssets product={detail.data} />}
    {!editing && <InitialVariantsModal open={variantsOpen} productName={form.name} suggestedColors={suggestedColors} value={initialVariants} onClose={() => setVariantsOpen(false)} onConfirm={(variants) => { setInitialVariants(variants); setVariantsError(null); setVariantsOpen(false); setDirty(true); }} />}
    <Modal open={statusConfirmationOpen} title={detail.data?.active ? 'Desativar produto' : 'Ativar produto'} onClose={() => !status.isPending && setStatusConfirmationOpen(false)} actions={<><Button variant="secondary" onClick={() => setStatusConfirmationOpen(false)} disabled={status.isPending}>Cancelar</Button><Button variant={detail.data?.active ? 'danger' : 'primary'} busy={status.isPending} onClick={() => status.mutate()}>Confirmar</Button></>}><p>{detail.data?.active ? 'O produto deixará de ficar disponível nos canais de venda. As variantes e o histórico serão preservados.' : 'O produto voltará a ficar disponível, respeitando o status e o estoque de cada variante.'}</p>{status.error && <div className="sf-alert" role="alert">{status.error instanceof ApiClientError ? status.error.response?.message : 'Não foi possível alterar o status.'}</div>}</Modal>
  </section>;
}
