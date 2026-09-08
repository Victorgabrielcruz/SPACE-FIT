import { ApiClientError } from '@space-fit/api-client';
import type { AdminLabelResponse, LabelPrintDataResponse } from '@space-fit/contracts';
import { Button, StatusBadge } from '@space-fit/ui';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useMemo, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { money } from '../../view-models/format';
import { Barcode } from '../stock/Barcode';
import { ProductThumb } from '../stock/ProductThumb';
import type { InventoryItem } from '../stock/stock-model';
import { inventoryRepository } from '../stock/stock-repository';

type SelectionStatus = 'loading' | 'ready' | 'missing' | 'error';
interface LabelSelection {
  item: InventoryItem;
  quantity: number;
  status: SelectionStatus;
  label: AdminLabelResponse | null;
  printData: LabelPrintDataResponse | null;
  error: string | null;
}

export function LabelsPage() {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const inventory = useQuery({
    queryKey: ['inventory'],
    queryFn: ({ signal }) => inventoryRepository.getSnapshot(signal),
    staleTime: 30_000,
  });
  const [search, setSearch] = useState('');
  const [selections, setSelections] = useState<LabelSelection[]>([]);
  const [preparing, setPreparing] = useState<string | null>(null);
  const [printing, setPrinting] = useState(false);
  const normalized = search.trim().toLocaleLowerCase('pt-BR');
  const results = useMemo(
    () =>
      normalized
        ? (inventory.data?.items ?? [])
            .filter((item) =>
              [
                item.product.name,
                item.variant.sku,
                item.variant.barcode ?? '',
                item.variant.color,
                item.variant.size,
              ]
                .join(' ')
                .toLocaleLowerCase('pt-BR')
                .includes(normalized),
            )
            .slice(0, 12)
        : [],
    [inventory.data?.items, normalized],
  );
  const totalLabels = selections.reduce(
    (sum, selection) => (selection.status === 'ready' ? sum + selection.quantity : sum),
    0,
  );

  function updateSelection(id: string, update: (selection: LabelSelection) => LabelSelection) {
    setSelections((current) =>
      current.map((selection) => (selection.item.id === id ? update(selection) : selection)),
    );
  }
  async function resolveLabel(item: InventoryItem, generate = false) {
    setPreparing(item.id);
    if (!selections.some((selection) => selection.item.id === item.id)) {
      setSelections((current) => [
        ...current,
        { item, quantity: 1, status: 'loading', label: null, printData: null, error: null },
      ]);
    } else {
      updateSelection(item.id, (selection) => ({ ...selection, status: 'loading', error: null }));
    }
    try {
      const label = generate
        ? await api.admin.generateLabel(item.id)
        : await api.admin.getLabelByVariant(item.id);
      const printData = await api.admin.getLabelPrintData(label.id);
      updateSelection(item.id, (selection) => ({
        ...selection,
        status: 'ready',
        label,
        printData,
        error: null,
      }));
      void queryClient.invalidateQueries({ queryKey: ['labels'] });
    } catch (error) {
      const missing = error instanceof ApiClientError && error.status === 404;
      updateSelection(item.id, (selection) => ({
        ...selection,
        status: missing ? 'missing' : 'error',
        error: missing
          ? 'Esta variante ainda não possui etiqueta.'
          : error instanceof ApiClientError
            ? (error.response?.message ?? error.message)
            : 'Falha ao preparar os dados de impressão.',
      }));
    } finally {
      setPreparing(null);
    }
  }
  function setQuantity(id: string, quantity: number) {
    updateSelection(id, (selection) => ({
      ...selection,
      quantity: Math.min(999, Math.max(1, Math.trunc(quantity) || 1)),
    }));
  }
  async function toggleLabel(selection: LabelSelection) {
    if (!selection.label || preparing) return;
    setPreparing(selection.item.id);
    try {
      const label = await api.admin.updateLabelStatus(selection.label.id, {
        active: !selection.label.active,
      });
      updateSelection(selection.item.id, (current) => ({ ...current, label, error: null }));
      void queryClient.invalidateQueries({ queryKey: ['labels'] });
    } catch (error) {
      updateSelection(selection.item.id, (current) => ({
        ...current,
        error:
          error instanceof ApiClientError
            ? (error.response?.message ?? error.message)
            : 'Não foi possível alterar o status da etiqueta.',
      }));
    } finally {
      setPreparing(null);
    }
  }
  async function print() {
    const ready = selections.filter((selection) => selection.status === 'ready' && selection.label);
    if (!ready.length || printing) return;
    setPrinting(true);
    try {
      const labelIds = ready.map((selection) => selection.label!.id);
      const batches = Array.from({ length: Math.ceil(labelIds.length / 100) }, (_, index) =>
        labelIds.slice(index * 100, (index + 1) * 100),
      );
      const values = (
        await Promise.all(batches.map((batch) => api.admin.getLabelsPrintData(batch)))
      ).flat();
      const byLabel = new Map(values.map((value) => [value.labelId, value]));
      if (byLabel.size !== ready.length) {
        throw new Error('A API não retornou todos os dados de impressão solicitados.');
      }
      setSelections((current) =>
        current.map((selection) =>
          selection.label
            ? { ...selection, printData: byLabel.get(selection.label.id) ?? null }
            : selection,
        ),
      );
      globalThis.setTimeout(() => globalThis.print(), 0);
    } catch (error) {
      setSelections((current) =>
        current.map((selection) =>
          selection.status === 'ready'
            ? {
                ...selection,
                error:
                  error instanceof ApiClientError
                    ? (error.response?.message ?? error.message)
                    : 'Falha ao atualizar os dados oficiais de impressão.',
              }
            : selection,
        ),
      );
    } finally {
      setPrinting(false);
    }
  }

  return (
    <section className="sf-labels-page sf-products-screen28">
      <header className="sf-products28-heading">
        <div>
          <span className="sf-eyebrow">Identificação &amp; gôndola</span>
          <h1>Etiquetas &amp; Códigos de Barras</h1>
          <p>
            Selecione variantes, confira os dados oficiais e prepare somente as etiquetas
            necessárias.
          </p>
        </div>
        <div className="sf-products28-heading-actions">
          <Link className="sf-button sf-button--secondary" to="/stock">
            <span className="material-symbols-outlined" aria-hidden="true">
              arrow_back
            </span>
            Voltar ao estoque
          </Link>
        </div>
      </header>
      <nav className="sf-catalog-tabs" aria-label="Seções do estoque">
        <NavLink to="/stock" end>
          <span>Visão geral</span>
        </NavLink>
        <NavLink to="/labels" end>
          <span>Etiquetas &amp; impressão</span>
        </NavLink>
      </nav>
      {inventory.isLoading ? (
        <LoadingState />
      ) : inventory.error ? (
        <QueryError error={inventory.error} retry={() => void inventory.refetch()} />
      ) : (
        <div className="sf-labels-layout">
          <section className="sf-label-selector">
            <div className="sf-label-search">
              <label htmlFor="label-product-search">Produto, SKU ou código de barras</label>
              <div>
                <span className="material-symbols-outlined" aria-hidden="true">
                  barcode_scanner
                </span>
                <input
                  id="label-product-search"
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Digite ou bipe um código..."
                  autoComplete="off"
                />
                <span className="sf-scan-indicator">SCAN</span>
              </div>
            </div>
            {normalized && (
              <div className="sf-label-results" aria-live="polite">
                {!results.length ? (
                  <EmptyState
                    title="Nenhuma variante encontrada"
                    description="Busque pelo nome, SKU ou código de barras cadastrado."
                  />
                ) : (
                  results.map((item) => {
                    const selected = selections.some((selection) => selection.item.id === item.id);
                    return (
                      <article key={item.id}>
                        <ProductThumb item={item} compact />
                        <div>
                          <strong>{item.product.name}</strong>
                          <span>
                            {item.variant.color} · Tam {item.variant.size}
                          </span>
                          <small className="sf-code">
                            {item.variant.sku} · {item.variant.barcode ?? 'sem código de barras'}
                          </small>
                        </div>
                        <Button
                          variant={selected ? 'ghost' : 'secondary'}
                          disabled={selected || preparing === item.id}
                          busy={preparing === item.id}
                          onClick={() => void resolveLabel(item)}
                        >
                          {selected ? 'Selecionada' : 'Selecionar'}
                        </Button>
                      </article>
                    );
                  })
                )}
              </div>
            )}
            <div className="sf-selected-labels-heading">
              <div>
                <h2>Variantes selecionadas</h2>
                <p>A quantidade de cópias é controlada individualmente e não depende do saldo.</p>
              </div>
              <strong>{totalLabels} etiqueta(s)</strong>
            </div>
            {!selections.length ? (
              <EmptyState
                title="Nenhuma etiqueta selecionada"
                description="Use a busca acima para adicionar produtos e variantes ao lote."
              />
            ) : (
              <div className="sf-selected-labels">
                {selections.map((selection) => (
                  <article key={selection.item.id}>
                    <ProductThumb item={selection.item} compact />
                    <div className="sf-selected-label-info">
                      <strong>{selection.item.product.name}</strong>
                      <span>
                        {selection.item.variant.color} · Tam {selection.item.variant.size}
                      </span>
                      <small className="sf-code">{selection.item.variant.sku}</small>
                      {selection.status === 'loading' && (
                        <span role="status">Carregando dados reais…</span>
                      )}
                      {selection.error && (
                        <span className="sf-label-error" role="alert">
                          {selection.error}
                        </span>
                      )}
                    </div>
                    {selection.status === 'ready' && (
                      <div className="sf-label-status">
                        <StatusBadge tone={selection.label?.active ? 'success' : 'neutral'}>
                          {selection.label?.active ? 'Etiqueta ativa' : 'Etiqueta inativa'}
                        </StatusBadge>
                        {can('LABEL_MANAGE') && (
                          <button
                            type="button"
                            disabled={preparing === selection.item.id}
                            onClick={() => void toggleLabel(selection)}
                          >
                            {selection.label?.active ? 'Desativar' : 'Ativar'}
                          </button>
                        )}
                      </div>
                    )}
                    {selection.status === 'missing' && can('LABEL_MANAGE') && (
                      <Button
                        variant="secondary"
                        busy={preparing === selection.item.id}
                        onClick={() => void resolveLabel(selection.item, true)}
                      >
                        Gerar etiqueta
                      </Button>
                    )}
                    {selection.status === 'error' && (
                      <Button variant="secondary" onClick={() => void resolveLabel(selection.item)}>
                        Tentar novamente
                      </Button>
                    )}
                    <label className="sf-label-quantity">
                      Cópias
                      <input
                        type="number"
                        min="1"
                        max="999"
                        step="1"
                        value={selection.quantity}
                        onChange={(event) =>
                          setQuantity(selection.item.id, Number(event.target.value))
                        }
                        disabled={selection.status !== 'ready'}
                      />
                    </label>
                    <button
                      className="sf-remove-selection"
                      aria-label={`Remover ${selection.item.product.name}, ${selection.item.variant.color}, tamanho ${selection.item.variant.size}`}
                      onClick={() =>
                        setSelections((current) =>
                          current.filter((item) => item.item.id !== selection.item.id),
                        )
                      }
                    >
                      <span className="material-symbols-outlined" aria-hidden="true">
                        close
                      </span>
                    </button>
                  </article>
                ))}
              </div>
            )}
          </section>
          <aside className="sf-label-preview-panel">
            <div className="sf-label-preview-heading">
              <div>
                <span className="sf-eyebrow">Pré-visualização</span>
                <h2>Folha A4 · Etiquetas 50 × 30 mm</h2>
              </div>
              <StatusBadge tone="accent">Escala de impressão</StatusBadge>
            </div>
            {!totalLabels ? (
              <EmptyState
                title="Prévia aguardando seleção"
                description="Somente etiquetas com dados oficiais carregados aparecem na impressão."
              />
            ) : (
              <div className="sf-print-sheet" aria-label={`Prévia de ${totalLabels} etiquetas`}>
                {selections
                  .filter((selection) => selection.status === 'ready' && selection.printData)
                  .flatMap((selection) =>
                    Array.from({ length: selection.quantity }, (_, index) => {
                      const data = selection.printData!;
                      const price = data.effectivePrice;
                      return (
                        <article
                          className="sf-physical-label"
                          key={`${selection.item.id}-${index}`}
                        >
                          <header>
                            <strong>SPACE FIT</strong>
                            <small>BOUTIQUE · ACTIVEWEAR</small>
                          </header>
                          <h3>{data.productName}</h3>
                          <p>REF: {data.sku}</p>
                          <p>
                            COR: {data.color} · TAM: {data.size}
                          </p>
                          <p>{data.categoryName}</p>
                          <Barcode value={data.barcode} />
                          <footer>
                            <strong>{money.format(price)}</strong>
                            <small>{data.code}</small>
                          </footer>
                        </article>
                      );
                    }),
                  )}
              </div>
            )}
            <div className="sf-print-actions">
              <div>
                <strong>{totalLabels} etiqueta(s)</strong>
                <span>Somente dados retornados pela API serão impressos.</span>
              </div>
              <Button onClick={() => void print()} busy={printing} disabled={!totalLabels}>
                <span className="material-symbols-outlined" aria-hidden="true">
                  print
                </span>
                Imprimir folha
              </Button>
            </div>
            <p className="sf-print-note">
              <span className="material-symbols-outlined" aria-hidden="true">
                print_connect
              </span>
              O navegador prepara a folha HTML para o spooler do sistema. O módulo não simula envio
              direto a impressoras nem histórico de emissões.
            </p>
          </aside>
        </div>
      )}
    </section>
  );
}
