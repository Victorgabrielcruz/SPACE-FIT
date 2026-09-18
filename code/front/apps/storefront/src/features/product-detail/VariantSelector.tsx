import type { PublicProductResponse, PublicVariantResponse } from '@space-fit/contracts';

import { colorValue } from '../catalog/catalog-model';
import { findVariant, isAvailable, productColors, productSizes, variantForColor } from './product-detail-model';

type Props = {
  product: PublicProductResponse;
  selected: PublicVariantResponse | null;
  onSelect: (variant: PublicVariantResponse | null) => void;
  onOpenSizeGuide: () => void;
};

export function VariantSelector({ product, selected, onSelect, onOpenSizeGuide }: Props) {
  const colors = productColors(product);
  const sizes = productSizes(product);
  return <div className="sf-product-variants">
    <fieldset><legend>Cor: <strong>{selected?.color ?? 'Selecione'}</strong></legend><div className="sf-product-colors">{colors.map((color) => {
      const variant = variantForColor(product, color, selected?.size ?? '');
      const active = selected?.color === color;
      return <button type="button" key={color} className={active ? 'is-active' : ''} aria-label={`Cor ${color}`} aria-pressed={active} title={color} onClick={() => onSelect(variant)} style={{ '--swatch': colorValue(color) } as React.CSSProperties}><span /></button>;
    })}</div></fieldset>
    <fieldset><div className="sf-product-size-title"><legend>Tamanho: <strong>{selected?.size ?? 'Selecione'}</strong></legend><button type="button" onClick={onOpenSizeGuide}>Guia de medidas</button></div><div className="sf-product-sizes">{sizes.map((size) => {
      const variant = findVariant(product, selected?.color ?? colors[0] ?? '', size);
      const available = isAvailable(variant);
      const active = selected?.id === variant?.id;
      return <button type="button" key={size} disabled={!available} className={active ? 'is-active' : ''} aria-pressed={active} onClick={() => onSelect(variant)}>{size}</button>;
    })}</div></fieldset>
  </div>;
}
