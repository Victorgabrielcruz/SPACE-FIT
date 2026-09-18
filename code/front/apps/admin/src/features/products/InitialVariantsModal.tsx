import { Button, Field, Modal } from '@space-fit/ui';
import { useEffect, useMemo, useState, type FormEvent, type KeyboardEvent } from 'react';

import {
  buildVariantRows,
  mergeVariantOptions,
  STANDARD_COLORS,
  STANDARD_SIZES,
  type InitialVariantSelection,
  variantSelectionKey,
} from './initial-variants';

type Props = {
  open: boolean;
  productName: string;
  suggestedColors: string[];
  value: InitialVariantSelection[];
  onClose: () => void;
  onConfirm: (value: InitialVariantSelection[]) => void;
};

export function InitialVariantsModal({ open, productName, suggestedColors, value, onClose, onConfirm }: Props) {
  const [sizes, setSizes] = useState<string[]>([]);
  const [colors, setColors] = useState<string[]>([]);
  const [customSizes, setCustomSizes] = useState<string[]>([]);
  const [customColors, setCustomColors] = useState<string[]>([]);
  const [customSize, setCustomSize] = useState('');
  const [customColor, setCustomColor] = useState('');
  const [quantities, setQuantities] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!open) return;
    setSizes([...new Set(value.map((item) => item.size))]);
    setColors([...new Set(value.map((item) => item.color))]);
    setCustomSizes(value.map((item) => item.size).filter((item) => !STANDARD_SIZES.some((size) => same(size, item))));
    setCustomColors(value.map((item) => item.color).filter((item) => !mergeVariantOptions(STANDARD_COLORS, suggestedColors).some((color) => same(color, item))));
    setQuantities(Object.fromEntries(value.map((item) => [variantSelectionKey(item.color, item.size), String(item.initialQuantity)])));
    setCustomSize('');
    setCustomColor('');
  }, [open, suggestedColors, value]);

  const sizeOptions = useMemo(() => mergeVariantOptions(STANDARD_SIZES, customSizes), [customSizes]);
  const colorOptions = useMemo(() => mergeVariantOptions(STANDARD_COLORS, suggestedColors, customColors), [customColors, suggestedColors]);
  const selections = useMemo<InitialVariantSelection[]>(() => colors.flatMap((color) => sizes.map((size) => ({
    color,
    size,
    initialQuantity: Number(quantities[variantSelectionKey(color, size)] ?? 0),
  }))), [colors, quantities, sizes]);
  const rows = useMemo(() => buildVariantRows(productName, selections), [productName, selections]);
  const valid = rows.length > 0 && rows.every((row) => Number.isSafeInteger(row.initialQuantity) && row.initialQuantity >= 0);

  function submit(event: FormEvent) {
    event.preventDefault();
    if (!valid) return;
    onConfirm(selections);
  }

  function addCustom(kind: 'size' | 'color') {
    const raw = kind === 'size' ? customSize : customColor;
    const clean = raw.trim();
    if (!clean) return;
    if (kind === 'size') {
      setCustomSizes((current) => mergeVariantOptions(current, [clean]));
      setSizes((current) => mergeVariantOptions(current, [clean]));
      setCustomSize('');
    } else {
      setCustomColors((current) => mergeVariantOptions(current, [clean]));
      setColors((current) => mergeVariantOptions(current, [clean]));
      setCustomColor('');
    }
  }

  function addOnEnter(event: KeyboardEvent<HTMLInputElement>, kind: 'size' | 'color') {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    addCustom(kind);
  }

  return <Modal surfaceClassName="sf-initial-variants-modal" open={open} title="Montar variantes iniciais" onClose={onClose} actions={<><Button variant="secondary" onClick={onClose}>Cancelar</Button><Button type="submit" form="initial-variants-form" disabled={!valid}>Aplicar variantes ({rows.length})</Button></>}>
    <form id="initial-variants-form" className="sf-initial-variants-form" onSubmit={submit}>
      <p className="sf-initial-variants-intro">Marque os tamanhos e as cores. Cada combinação vira uma variante com SKU próprio e o saldo informado.</p>
      <section className="sf-variant-choice-section"><h3>1. Tamanhos</h3><div className="sf-variant-choice-grid">{sizeOptions.map((size) => <label key={size}><input type="checkbox" checked={sizes.some((item) => same(item, size))} onChange={() => setSizes((current) => toggle(current, size))} /><span>{size}</span></label>)}</div><Field label="Outro tamanho"><span className="sf-inline-option"><input value={customSize} maxLength={40} onChange={(event) => setCustomSize(event.target.value)} onKeyDown={(event) => addOnEnter(event, 'size')} placeholder="Ex.: XGG ou 42" /><Button type="button" variant="secondary" onClick={() => addCustom('size')} disabled={!customSize.trim()}>Adicionar</Button></span></Field></section>
      <section className="sf-variant-choice-section"><h3>2. Cores</h3><div className="sf-variant-choice-grid sf-variant-choice-grid--colors">{colorOptions.map((color) => <label key={color}><input type="checkbox" checked={colors.some((item) => same(item, color))} onChange={() => setColors((current) => toggle(current, color))} /><span>{color}</span></label>)}</div><Field label="Outra cor"><span className="sf-inline-option"><input value={customColor} maxLength={80} onChange={(event) => setCustomColor(event.target.value)} onKeyDown={(event) => addOnEnter(event, 'color')} placeholder="Ex.: Lavanda" /><Button type="button" variant="secondary" onClick={() => addCustom('color')} disabled={!customColor.trim()}>Adicionar</Button></span></Field></section>
      <section className="sf-variant-choice-section"><h3>3. Quantidade inicial por combinação</h3>{rows.length === 0 ? <div className="sf-inline-empty"><strong>Selecione ao menos um tamanho e uma cor</strong><p>As combinações aparecerão aqui para você informar as unidades.</p></div> : <div className="sf-initial-variant-table-wrap"><table className="sf-initial-variant-table"><thead><tr><th>Cor</th><th>Tamanho</th><th>SKU gerado</th><th>Unidades</th></tr></thead><tbody>{rows.map((row) => { const key = variantSelectionKey(row.color, row.size); return <tr key={key}><td>{row.color}</td><td>{row.size}</td><td className="sf-code">{row.sku}</td><td><input aria-label={`Quantidade inicial de ${row.color}, tamanho ${row.size}`} type="number" inputMode="numeric" min="0" max="999999" step="1" required value={quantities[key] ?? '0'} onChange={(event) => setQuantities((current) => ({ ...current, [key]: event.target.value }))} /></td></tr>; })}</tbody></table></div>}</section>
    </form>
  </Modal>;
}

function toggle(values: string[], value: string) {
  return values.some((item) => same(item, value)) ? values.filter((item) => !same(item, value)) : [...values, value];
}

function same(left: string, right: string) {
  return left.trim().localeCompare(right.trim(), 'pt-BR', { sensitivity: 'accent' }) === 0;
}
