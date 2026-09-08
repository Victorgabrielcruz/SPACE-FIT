import type { InventoryItem } from './stock-model';

export function ProductThumb({ item, compact = false }: { item: InventoryItem; compact?: boolean }) {
  return item.imageUrl ? (
    <img
      className={`sf-stock-thumb ${compact ? 'is-compact' : ''}`}
      src={item.imageUrl}
      alt={`${item.product.name}, ${item.variant.color}`}
      loading="lazy"
    />
  ) : (
    <div className={`sf-stock-thumb sf-stock-thumb--empty ${compact ? 'is-compact' : ''}`} role="img" aria-label={`${item.product.name}, sem imagem`}>
      <span className="material-symbols-outlined" aria-hidden="true">checkroom</span>
    </div>
  );
}
