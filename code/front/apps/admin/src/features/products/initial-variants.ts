import { generateSku } from './sku';

export type InitialVariantSelection = {
  color: string;
  size: string;
  initialQuantity: number;
};

export const STANDARD_SIZES = ['PP', 'P', 'M', 'G', 'GG', 'Único'] as const;
export const STANDARD_COLORS = [
  'Preto',
  'Branco',
  'Off White',
  'Marinho',
  'Azul',
  'Verde',
  'Oliva',
  'Cinza',
  'Bege',
  'Marrom',
  'Rosa',
  'Vermelho',
] as const;

export function variantSelectionKey(color: string, size: string) {
  return `${color.trim().toLocaleLowerCase('pt-BR')}::${size.trim().toLocaleLowerCase('pt-BR')}`;
}

export function mergeVariantOptions(...groups: readonly (readonly string[])[]) {
  const options = new Map<string, string>();
  groups.flat().forEach((value) => {
    const clean = value.trim();
    if (clean) options.set(optionKey(clean), clean);
  });
  return [...options.values()];
}

function optionKey(value: string) {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLocaleLowerCase('pt-BR')
    .replace(/[^a-z0-9]+/g, '');
}

export function buildVariantRows(productName: string, selections: InitialVariantSelection[]) {
  const occupied: string[] = [];
  return selections.map((selection) => {
    const sku = generateSku({
      productName,
      color: selection.color,
      size: selection.size,
      existingSkus: occupied,
    });
    occupied.push(sku);
    return { ...selection, sku };
  });
}
